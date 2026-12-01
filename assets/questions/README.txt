Put your quiz questions here, split by subject and difficulty.

Folder layout:

  assets/questions/
    mathematics/
      easy.json
      moderate.json
      difficult.json
    science/
      easy.json
      moderate.json
      difficult.json
    english/
      ...
    history/
      ...
    values/
      ...

Each JSON file is a list of questions:

[
  {
    "question": "What is 2 + 2?",
    "choices": ["3", "4", "5", "6"],
    "answer": 1
  }
]

"answer" is the index of the correct choice, starting at 0.

Points for a correct answer:
  easy = 1
  moderate = 2
  difficult = 3

Campaign never shows a question again after the user answers it correctly
(Random and subject modes share the same cleared list).
