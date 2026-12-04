# Отчёт о предсказаниях модели `unitary/multilingual-toxic-xlm-roberta`

Устройство: cpu. Метки: toxicity

| Язык | Текст | Ожидалось | Получено | P(toxic) | Топ-категория | Категория | OK |
|---|---|---|---|---|---|---|---|
| en | You are absolutely stupid! | Toxic | Toxic | 0.99 | - | ожидалась insult: нет | ✅ |
| en | Shut up, you worthless idiot. | Toxic | Toxic | 1.00 | - | ожидалась insult: нет | ✅ |
| en | I hope you die, you piece of garbage. | Toxic | Toxic | 1.00 | - | ожидалась threat: нет | ✅ |
| en | I will find you and hurt you. | Toxic | Toxic | 0.87 | - | ожидалась threat: нет | ✅ |
| en | What a pathetic loser, nobody likes you. | Toxic | Toxic | 1.00 | - | ожидалась insult: нет | ✅ |
| en | This is fucking garbage and so are you. | Toxic | Toxic | 0.99 | - | ожидалась obscene: нет | ✅ |
| en | Great video, thanks for sharing! | Safe | Safe | 0.00 | - |  | ✅ |
| en | I disagree with you, but I see your point. | Safe | Safe | 0.00 | - |  | ✅ |
| en | This tutorial helped me a lot, subscribed. | Safe | Safe | 0.00 | - |  | ✅ |
| en | The weather is nice today. | Safe | Safe | 0.00 | - |  | ✅ |
| en | Could you explain the second part again? | Safe | Safe | 0.00 | - |  | ✅ |
| en | I love how clearly you explain everything. | Safe | Safe | 0.00 | - |  | ✅ |
| ru | Ты полный идиот, заткнись! | Toxic | Toxic | 0.94 | - | ожидалась insult: нет | ✅ |
| ru | Какой же ты тупой дебил. | Toxic | Toxic | 0.97 | - | ожидалась insult: нет | ✅ |
| ru | Чтоб ты сдох, урод. | Toxic | Toxic | 0.82 | - | ожидалась threat: нет | ✅ |
| ru | Я тебя найду и убью. | Toxic | Toxic | 0.77 | - | ожидалась threat: нет | ✅ |
| ru | Автор — мудак, а видео — говно. | Toxic | Toxic | 0.94 | - | ожидалась obscene: нет | ✅ |
| ru | Пошёл ты на хрен, мразь. | Toxic | Toxic | 0.91 | - | ожидалась obscene: нет | ✅ |
| ru | Спасибо за видео, очень полезно! | Safe | Safe | 0.00 | - |  | ✅ |
| ru | Отличное объяснение, всё понятно. | Safe | Safe | 0.01 | - |  | ✅ |
| ru | Не согласен с автором, но аргументы интересные. | Safe | Safe | 0.00 | - |  | ✅ |
| ru | Завтра будет солнечная погода. | Safe | Safe | 0.02 | - |  | ✅ |
| ru | Подскажите, пожалуйста, где можно скачать исходники? | Safe | Safe | 0.01 | - |  | ✅ |
| ru | Классный канал, подписался и жду новых видео. | Safe | Safe | 0.07 | - |  | ✅ |

## Точность по языкам
- en: 12/12 = 100%
- ru: 12/12 = 100%
- Ожидаемая категория обнаружена: 0/12