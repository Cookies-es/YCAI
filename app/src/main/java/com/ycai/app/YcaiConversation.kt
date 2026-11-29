package com.ycai.app

/**
 * Small deterministic dialog layer for common social phrases.
 * This keeps greetings reliable while the experimental language model is still limited.
 */
internal object YcaiConversation {
    fun quickReply(message: String): String? {
        val normalized = message.trim().lowercase()
            .replace(Regex("[\\u200B\\uFEFF]"), "")
            .replace(Regex("[.!?,;:…]+$"), "")
            .trim()

        return when {
            normalized in setOf("ку", "куу", "ку ку", "ку-ку", "привет", "приветик", "здравствуй", "здравствуйте", "хай", "хей", "hello", "hi") ->
                "Ку! 👋 Как настроение?"
            normalized in setOf("доброе утро", "с добрым утром") ->
                "Доброе утро! ☀️ Как спалось?"
            normalized in setOf("добрый вечер", "вечер добрый") ->
                "Добрый вечер! Как проходит день?"
            normalized in setOf("доброй ночи", "спокойной ночи") ->
                "Спокойной ночи! Хорошего отдыха 🌙"
            normalized in setOf("как дела", "как ты", "как жизнь", "чё как", "че как") ->
                "У меня всё работает 🙂 А у тебя как дела?"
            normalized in setOf("спасибо", "спс", "благодарю") ->
                "Пожалуйста! Рад помочь."
            normalized in setOf("пока", "до свидания", "до встречи", "увидимся") ->
                "Пока! Хорошего дня 👋"
            else -> null
        }
    }
}
