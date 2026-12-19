package com.example.pokervision.model

/**
 * Итог оценки руки.
 *
 * @param rank лучшая комбинация.
 * @param bestFive ровно 5 карт, образующих лучшую комбинацию.
 * @param description описание комбинации на русском языке.
 */
data class HandResult(
    val rank: HandRank,
    val bestFive: List<Card>,
    val description: String,
)
