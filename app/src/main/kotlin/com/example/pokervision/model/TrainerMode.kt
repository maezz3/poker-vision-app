package com.example.pokervision.model

/** Режимы-тренажёры приложения с раздельной статистикой. */
enum class TrainerMode(
    val shortName: String,
    val fullName: String,
) {
    GUESS(shortName = "Угадай", fullName = "Угадай комбинацию"),
    COLLECT(shortName = "Собери", fullName = "Собери комбинацию"),
    WINNER(shortName = "Кто выиграл", fullName = "Кто выиграл?"),
}
