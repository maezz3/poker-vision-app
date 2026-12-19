package com.example.pokervision.model

import com.example.pokervision.poker.Winner

/** Символ масти для бейджей и описаний. */
val Suit.symbol: String
    get() = when (this) {
        Suit.HEARTS -> "♥"
        Suit.DIAMONDS -> "♦"
        Suit.CLUBS -> "♣"
        Suit.SPADES -> "♠"
    }

/** Название масти на русском (в именительном падеже множественного числа). */
val Suit.russianName: String
    get() = when (this) {
        Suit.HEARTS -> "черви"
        Suit.DIAMONDS -> "бубны"
        Suit.CLUBS -> "трефы"
        Suit.SPADES -> "пики"
    }

/** Короткое обозначение достоинства: 2–10, J, Q, K, A (латинские индексы). */
val Rank.shortLabel: String
    get() = when (this) {
        Rank.JACK -> "J"
        Rank.QUEEN -> "Q"
        Rank.KING -> "K"
        Rank.ACE -> "A"
        else -> value.toString()
    }

/** Короткая запись карты, например «A♠». */
val Card.shortLabel: String
    get() = "${rank.shortLabel}${suit.symbol}"

/** Название комбинации на русском. */
val HandRank.russianName: String
    get() = when (this) {
        HandRank.ROYAL_FLUSH -> "Флеш-рояль"
        HandRank.STRAIGHT_FLUSH -> "Стрит-флеш"
        HandRank.FOUR_OF_A_KIND -> "Каре"
        HandRank.FULL_HOUSE -> "Фулл-хаус"
        HandRank.FLUSH -> "Флеш"
        HandRank.STRAIGHT -> "Стрит"
        HandRank.THREE_OF_A_KIND -> "Тройка"
        HandRank.TWO_PAIR -> "Две пары"
        HandRank.ONE_PAIR -> "Пара"
        HandRank.HIGH_CARD -> "Старшая карта"
    }

/** Подпись исхода раздачи «Кто выиграл?». */
val Winner.russianName: String
    get() = when (this) {
        Winner.FIRST -> "Игрок 1"
        Winner.SECOND -> "Игрок 2"
        Winner.TIE -> "Ничья"
    }
