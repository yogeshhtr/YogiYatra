package com.yogi.yatra

import kotlin.random.Random

/** Kinds of squares on the trail. */
enum class Sq(val emoji: String) {
    START("🏯"), SHOP("🛍"), TEA("☕"), BUS("🚌"), FEST("🎉"), BLESS("🛕"), SLIDE("⛰"), REST("🛶"), PERMIT("📜"),
    ALT("❄"), YAK("🐃"), ZIP("🪂"), STORM("🌧"), HELI("🚁"), GOAL("🏁")
}

class Square(val kind: Sq, val name: String)

/** A trekker. [bot] = played by the phone. */
class Player(val name: String, val color: Int, val bot: Boolean) {
    var pos = 0
    var money = 5000
    var energy = 10
    var skip = 0
    var jacket = false
    var diamox = false
    var permit = false
}

/**
 * Yogi Yatra: a race from Kathmandu to Everest Base Camp. Each turn: walk (1 die, -1 energy), take the bus
 * (2 dice, Rs 400, only on the road below Muktinath) or rest (+3 energy). Squares bring teahouses, altitude,
 * landslides, yak jams, festivals, blessings, shops and shortcuts. The first to reach base camp wins.
 */
class Game(val players: List<Player>) {
    var turn = 0
    val log = ArrayList<String>()
    var winner: Player? = null
    /** a choice the current player must make before the turn ends (shop or helicopter) */
    var pending: Sq? = null

    val cur: Player get() = players[turn]

    companion object {
        const val ROAD_END = 20   // buses run below Muktinath
        val BOARD = listOf(
            Square(Sq.START, "Kathmandu"), Square(Sq.SHOP, "Thamel"), Square(Sq.TEA, "Teahouse"), Square(Sq.BUS, "Bus park"),
            Square(Sq.FEST, "Dashain"), Square(Sq.BLESS, "Bhaktapur"), Square(Sq.SLIDE, "Landslide"), Square(Sq.TEA, "Teahouse"),
            Square(Sq.REST, "Pokhara"), Square(Sq.PERMIT, "Permit office"), Square(Sq.ALT, "High pass"), Square(Sq.TEA, "Teahouse"),
            Square(Sq.YAK, "Yak jam"), Square(Sq.BLESS, "Temple"), Square(Sq.FEST, "Tihar"), Square(Sq.SLIDE, "Landslide"),
            Square(Sq.SHOP, "Jomsom"), Square(Sq.ZIP, "Zipline"), Square(Sq.ALT, "Thorong La"), Square(Sq.TEA, "Teahouse"),
            Square(Sq.BLESS, "Muktinath"), Square(Sq.STORM, "Storm"), Square(Sq.YAK, "Yak jam"), Square(Sq.HELI, "Helipad"),
            Square(Sq.TEA, "Teahouse"), Square(Sq.ALT, "Lukla ridge"), Square(Sq.SLIDE, "Landslide"), Square(Sq.FEST, "Lhosar"),
            Square(Sq.SHOP, "Namche Bazaar"), Square(Sq.ALT, "Khumjung"), Square(Sq.TEA, "Teahouse"), Square(Sq.BLESS, "Tengboche"),
            Square(Sq.STORM, "Storm"), Square(Sq.YAK, "Yak jam"), Square(Sq.ALT, "Dingboche"), Square(Sq.TEA, "Teahouse"),
            Square(Sq.SLIDE, "Moraine"), Square(Sq.ALT, "Lobuche"), Square(Sq.REST, "Gorak Shep"), Square(Sq.GOAL, "Everest Base Camp")
        )
        val LAST = BOARD.size - 1
        val COLORS = listOf(0xFFE53935.toInt(), 0xFF1E88E5.toInt(), 0xFF43A047.toInt(), 0xFFFDD835.toInt())
    }

    private fun say(s: String) { log.add(0, s); if (log.size > 40) log.removeAt(log.size - 1) }

    fun canBus(): Boolean = cur.pos < ROAD_END && cur.money >= 400
    fun canWalk(): Boolean = cur.energy > 0

    fun roll(): Int = Random.nextInt(1, 7)

    /** Walk: one die, costs 1 energy. Returns the dice rolled. */
    fun walk(): List<Int> {
        val d = roll()
        cur.energy -= 1
        say("🚶 ${cur.name} walks $d")
        move(d)
        return listOf(d)
    }

    fun bus(): List<Int> {
        val a = roll(); val b = roll()
        cur.money -= 400
        say("🚌 ${cur.name} takes the bus: ${a + b} (Rs 400)")
        move(a + b)
        return listOf(a, b)
    }

    fun rest() {
        cur.energy = minOf(12, cur.energy + 3)
        say("😴 ${cur.name} rests: energy ${cur.energy}")
        endTurn()
    }

    private fun move(steps: Int) {
        val p = cur
        p.pos = minOf(LAST, p.pos + steps)
        land()
    }

    /** what happens on the square */
    private fun land() {
        val p = cur
        val sq = BOARD[p.pos]
        when (sq.kind) {
            Sq.GOAL -> { winner = p; say("🏁 ${p.name} reaches Everest Base Camp!"); return }
            Sq.TEA -> if (p.money >= 300) { p.money -= 300; p.energy = minOf(12, p.energy + 3); say("☕ Dal bhat at the teahouse: +3 energy (Rs 300)") }
                else say("☕ No money for the teahouse…")
            Sq.FEST -> {
                var got = 0
                for (o in players) if (o !== p && o.money >= 200) { o.money -= 200; got += 200 }
                p.money += got
                say("🎉 ${sq.name}! Everyone gives ${p.name} tika money: Rs $got")
            }
            Sq.BLESS -> blessing()
            Sq.SLIDE -> { p.pos = maxOf(0, p.pos - 3); say("⛰ Landslide! ${p.name} goes back 3"); }
            Sq.REST -> { p.energy = minOf(12, p.energy + 2); say("🛶 ${sq.name}: a lovely rest, +2 energy") }
            Sq.PERMIT -> if (!p.permit) {
                if (p.money >= 1000) { p.money -= 1000; p.permit = true; say("📜 Trekking permit bought (Rs 1000)") }
                else { p.skip = 1; say("📜 No money for the permit: wait a turn") }
            }
            Sq.ALT -> {
                val loss = if (p.diamox) 1 else 3
                p.energy -= loss
                say("❄ ${sq.name}: thin air, -$loss energy" + if (p.diamox) " (Diamox helps)" else "")
                if (p.energy < 0) { p.energy = 3; p.pos = maxOf(0, p.pos - 5); say("🩺 Altitude sickness! Rescued 5 squares down") }
            }
            Sq.YAK -> { p.skip = 1; say("🐃 A yak caravan blocks the trail: ${p.name} misses a turn") }
            Sq.ZIP -> { p.pos = minOf(LAST, p.pos + 4); say("🪂 Zipline! ${p.name} flies 4 ahead"); if (BOARD[p.pos].kind != Sq.ZIP) { land(); return } }
            Sq.STORM -> if (p.jacket) say("🌧 Storm, but the down jacket keeps ${p.name} warm") else { p.energy -= 2; say("🌧 Storm! -2 energy") }
            Sq.SHOP -> { pending = Sq.SHOP; return }
            Sq.HELI -> { pending = Sq.HELI; return }
            Sq.BUS -> { p.pos += 2; say("🚌 A friendly driver gives a lift: +2"); land(); return }
            Sq.START -> {}
        }
        endTurn()
    }

    fun buy(item: String) {
        val p = cur
        when (item) {
            "jacket" -> if (!p.jacket && p.money >= 800) { p.money -= 800; p.jacket = true; say("🧥 ${p.name} buys a down jacket") }
            "diamox" -> if (!p.diamox && p.money >= 500) { p.money -= 500; p.diamox = true; say("💊 ${p.name} buys Diamox") }
            "food" -> if (p.money >= 300) { p.money -= 300; p.energy = minOf(12, p.energy + 4); say("🍫 Snacks: +4 energy") }
        }
    }

    fun heli(take: Boolean) {
        val p = cur
        if (take && p.money >= 1500) { p.money -= 1500; p.pos = minOf(LAST, p.pos + 6); say("🚁 ${p.name} flies 6 ahead (Rs 1500)"); pending = null; land(); return }
        pending = null
        endTurn()
    }

    fun closeShop() { pending = null; endTurn() }

    private fun blessing() {
        val p = cur
        when (Random.nextInt(4)) {
            0 -> { p.money += 500; say("🛕 Blessing: a kind stranger gives Rs 500") }
            1 -> { p.energy = minOf(12, p.energy + 3); say("🛕 Blessing: you feel strong, +3 energy") }
            2 -> { p.pos = minOf(LAST, p.pos + 2); say("🛕 Blessing: a porter shows a shortcut, +2") }
            else -> if (!p.jacket) { p.jacket = true; say("🛕 Blessing: a monk gives a warm jacket") } else { p.money += 300; say("🛕 Blessing: Rs 300 for your trek") }
        }
    }

    fun endTurn() {
        if (winner != null) return
        var guard = 0
        do {
            turn = (turn + 1) % players.size
            if (cur.skip > 0) { cur.skip--; say("⏸ ${cur.name} waits"); continue }
            break
        } while (guard++ < 10)
    }

    /** the computer's choice for its turn: "walk", "bus" or "rest" */
    fun botChoice(): String {
        val p = cur
        return when {
            p.energy <= 1 -> "rest"
            canBus() && p.money > 1800 && p.energy >= 2 -> "bus"
            p.energy <= 3 && BOARD.subList(p.pos + 1, minOf(LAST, p.pos + 6) + 1).any { it.kind == Sq.ALT } -> "rest"
            else -> "walk"
        }
    }

    /** the computer at a shop or helipad */
    fun botPending() {
        val p = cur
        when (pending) {
            Sq.SHOP -> {
                if (!p.diamox && p.money >= 1300) buy("diamox")
                if (!p.jacket && p.money >= 1600) buy("jacket")
                if (p.energy < 5 && p.money >= 600) buy("food")
                closeShop()
            }
            Sq.HELI -> heli(p.money >= 2500)
            else -> {}
        }
    }
}
