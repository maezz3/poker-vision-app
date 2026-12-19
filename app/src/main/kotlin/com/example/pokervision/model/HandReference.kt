package com.example.pokervision.model

/** Справочная информация о комбинации для экрана «Справочник». */
data class HandReferenceInfo(
    val rank: HandRank,
    val description: String,
    val example: List<Card>,
    val odds: String,
)

/** 10 покерных комбинаций от сильнейшей к слабейшей с примерами и редкостью. */
val HandReference: List<HandReferenceInfo> = listOf(
    HandReferenceInfo(
        rank = HandRank.ROYAL_FLUSH,
        description = "Пять старших карт одной масти: туз, король, дама, валет, 10.",
        example = listOf(
            Card(Rank.TEN, Suit.SPADES),
            Card(Rank.JACK, Suit.SPADES),
            Card(Rank.QUEEN, Suit.SPADES),
            Card(Rank.KING, Suit.SPADES),
            Card(Rank.ACE, Suit.SPADES),
        ),
        odds = "≈ 1 из 649 740",
    ),
    HandReferenceInfo(
        rank = HandRank.STRAIGHT_FLUSH,
        description = "Пять последовательных карт одной масти.",
        example = listOf(
            Card(Rank.FIVE, Suit.HEARTS),
            Card(Rank.SIX, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.EIGHT, Suit.HEARTS),
            Card(Rank.NINE, Suit.HEARTS),
        ),
        odds = "≈ 1 из 72 193",
    ),
    HandReferenceInfo(
        rank = HandRank.FOUR_OF_A_KIND,
        description = "Четыре карты одного достоинства плюс кикер.",
        example = listOf(
            Card(Rank.ACE, Suit.CLUBS),
            Card(Rank.ACE, Suit.DIAMONDS),
            Card(Rank.ACE, Suit.HEARTS),
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.KING, Suit.DIAMONDS),
        ),
        odds = "≈ 1 из 4 165",
    ),
    HandReferenceInfo(
        rank = HandRank.FULL_HOUSE,
        description = "Три карты одного достоинства и пара другого.",
        example = listOf(
            Card(Rank.KING, Suit.CLUBS),
            Card(Rank.KING, Suit.HEARTS),
            Card(Rank.KING, Suit.DIAMONDS),
            Card(Rank.SEVEN, Suit.CLUBS),
            Card(Rank.SEVEN, Suit.DIAMONDS),
        ),
        odds = "≈ 1 из 694",
    ),
    HandReferenceInfo(
        rank = HandRank.FLUSH,
        description = "Пять карт одной масти, не идущие по порядку.",
        example = listOf(
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.JACK, Suit.SPADES),
            Card(Rank.EIGHT, Suit.SPADES),
            Card(Rank.SIX, Suit.SPADES),
            Card(Rank.THREE, Suit.SPADES),
        ),
        odds = "≈ 1 из 509",
    ),
    HandReferenceInfo(
        rank = HandRank.STRAIGHT,
        description = "Пять последовательных карт разных мастей. Туз может быть младше: Т-2-3-4-5.",
        example = listOf(
            Card(Rank.FIVE, Suit.DIAMONDS),
            Card(Rank.SIX, Suit.SPADES),
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.EIGHT, Suit.CLUBS),
            Card(Rank.NINE, Suit.DIAMONDS),
        ),
        odds = "≈ 1 из 255",
    ),
    HandReferenceInfo(
        rank = HandRank.THREE_OF_A_KIND,
        description = "Три карты одного достоинства и два кикера.",
        example = listOf(
            Card(Rank.QUEEN, Suit.CLUBS),
            Card(Rank.QUEEN, Suit.DIAMONDS),
            Card(Rank.QUEEN, Suit.HEARTS),
            Card(Rank.NINE, Suit.SPADES),
            Card(Rank.FOUR, Suit.CLUBS),
        ),
        odds = "≈ 1 из 47",
    ),
    HandReferenceInfo(
        rank = HandRank.TWO_PAIR,
        description = "Две пары разных достоинств и кикер.",
        example = listOf(
            Card(Rank.JACK, Suit.SPADES),
            Card(Rank.JACK, Suit.HEARTS),
            Card(Rank.SIX, Suit.DIAMONDS),
            Card(Rank.SIX, Suit.CLUBS),
            Card(Rank.ACE, Suit.CLUBS),
        ),
        odds = "≈ 1 из 21",
    ),
    HandReferenceInfo(
        rank = HandRank.ONE_PAIR,
        description = "Две карты одного достоинства и три кикера.",
        example = listOf(
            Card(Rank.TEN, Suit.HEARTS),
            Card(Rank.TEN, Suit.SPADES),
            Card(Rank.KING, Suit.DIAMONDS),
            Card(Rank.SIX, Suit.CLUBS),
            Card(Rank.TWO, Suit.SPADES),
        ),
        odds = "≈ 1 из 2,4",
    ),
    HandReferenceInfo(
        rank = HandRank.HIGH_CARD,
        description = "Комбинации нет — играет старшая карта, затем следующие по старшинству.",
        example = listOf(
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.KING, Suit.DIAMONDS),
            Card(Rank.NINE, Suit.CLUBS),
            Card(Rank.SIX, Suit.HEARTS),
            Card(Rank.THREE, Suit.SPADES),
        ),
        odds = "≈ 50%",
    ),
)
