# YCAI instruction dataset

Create a UTF-8 JSONL file with one object per line:

```json
{"instruction":"Объясни, что такое переменная в Python.","response":"Переменная — это имя, которое ссылается на значение..."}
```

Only include text you wrote, have permission to use, or that is licensed for this purpose. Do not put private conversations, personal data, passwords, API keys, or sensitive information into training data. Review every response for factual accuracy and safety. Split training and validation examples before tuning; do not evaluate on the training set.

A model trained from random initialization first needs a substantial, clean pretraining corpus. Instruction tuning does not replace pretraining and cannot make an untrained checkpoint into a capable assistant.
