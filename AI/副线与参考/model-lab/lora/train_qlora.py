"""最小 QLoRA 微调：把用户问题分类到固定意图。

需要 NVIDIA GPU（1.5B 模型 4bit 微调约 8~10G 显存）。

用法：
  pip install -r lora/requirements.txt
  python lora/train_qlora.py --data lora/data/sample.jsonl --epochs 3
"""

import argparse

import torch
from datasets import load_dataset
from peft import LoraConfig, get_peft_model, prepare_model_for_kbit_training
from transformers import (
    AutoModelForCausalLM,
    AutoTokenizer,
    BitsAndBytesConfig,
    DataCollatorForSeq2Seq,
    Trainer,
    TrainingArguments,
)

SYSTEM_PROMPT = (
    "你是保险客服的意图分类器。只输出一个意图标签，不要解释、不要标点。\n"
    "候选标签：policy_query（查保单信息）、claim_progress（查理赔进度）、"
    "coverage_scope（问保障范围）、surrender_value（问退保金额）、human_service（转人工）。"
)
TARGET_MODULES = ["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"]


def build_example(tokenizer, question, intent, max_len):
    messages = [
        {"role": "system", "content": SYSTEM_PROMPT},
        {"role": "user", "content": question},
    ]
    prompt = tokenizer.apply_chat_template(messages, tokenize=False, add_generation_prompt=True)
    prompt_ids = tokenizer(prompt, add_special_tokens=False)["input_ids"]
    answer_ids = tokenizer(intent, add_special_tokens=False)["input_ids"] + [tokenizer.eos_token_id]
    input_ids = (prompt_ids + answer_ids)[:max_len]
    labels = ([-100] * len(prompt_ids) + answer_ids)[:max_len]
    return {"input_ids": input_ids, "labels": labels, "attention_mask": [1] * len(input_ids)}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", default="lora/data/sample.jsonl")
    parser.add_argument("--model", default="Qwen/Qwen2.5-1.5B-Instruct")
    parser.add_argument("--output", default="lora/out")
    parser.add_argument("--epochs", type=float, default=3)
    parser.add_argument("--max-len", type=int, default=512)
    args = parser.parse_args()

    tokenizer = AutoTokenizer.from_pretrained(args.model, trust_remote_code=True)
    if tokenizer.pad_token is None:
        tokenizer.pad_token = tokenizer.eos_token

    bnb = BitsAndBytesConfig(
        load_in_4bit=True,
        bnb_4bit_quant_type="nf4",
        bnb_4bit_compute_dtype=torch.float16,
        bnb_4bit_use_double_quant=True,
    )
    model = AutoModelForCausalLM.from_pretrained(
        args.model, quantization_config=bnb, device_map="auto", trust_remote_code=True
    )
    model = prepare_model_for_kbit_training(model)
    model = get_peft_model(
        model,
        LoraConfig(
            r=8,
            lora_alpha=16,
            lora_dropout=0.05,
            bias="none",
            task_type="CAUSAL_LM",
            target_modules=TARGET_MODULES,
        ),
    )
    model.print_trainable_parameters()

    ds = load_dataset("json", data_files=args.data, split="train")
    ds = ds.map(
        lambda x: build_example(tokenizer, x["question"], x["intent"], args.max_len),
        remove_columns=ds.column_names,
    )

    trainer = Trainer(
        model=model,
        args=TrainingArguments(
            output_dir=args.output,
            num_train_epochs=args.epochs,
            per_device_train_batch_size=1,
            gradient_accumulation_steps=8,
            learning_rate=2e-4,
            logging_steps=1,
            save_strategy="no",
            fp16=True,
            report_to="none",
            remove_unused_columns=False,
        ),
        train_dataset=ds,
        data_collator=DataCollatorForSeq2Seq(tokenizer, padding=True),
    )
    trainer.train()

    model.save_pretrained(args.output)
    tokenizer.save_pretrained(args.output)

    # 训练后抽查：生成的标签应该和训练数据一致
    model.eval()
    for row in ds.select(range(min(3, len(ds)))):
        input_ids = torch.tensor([row["input_ids"]], device=model.device)
        out = model.generate(input_ids, max_new_tokens=8, do_sample=False)
        print("生成结果:", tokenizer.decode(out[0][input_ids.shape[1]:], skip_special_tokens=True))


if __name__ == "__main__":
    main()
