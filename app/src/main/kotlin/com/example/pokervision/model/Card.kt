package com.example.pokervision.model

/** Игральная карта: достоинство + масть. */
data class Card(
    val rank: Rank,
    val suit: Suit,
)

/**
 * Полная колода из 52 карт для ручного выбора: по убыванию достоинства
 * (A, K, Q, J, 10…2), внутри строки — ♠ ♥ ♦ ♣.
 */
val StandardDeck: List<Card> = Rank.entries.reversed().flatMap { rank ->
    listOf(Suit.SPADES, Suit.HEARTS, Suit.DIAMONDS, Suit.CLUBS).map { suit -> Card(rank, suit) }
}
