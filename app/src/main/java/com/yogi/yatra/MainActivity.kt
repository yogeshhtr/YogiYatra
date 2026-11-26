package com.yogi.yatra

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val h = Handler(Looper.getMainLooper())
    private lateinit var col: LinearLayout
    private var game: Game? = null
    private var busy = false

    // setup choices
    private var count = 2
    private val bots = booleanArrayOf(false, true, true, true)
    private val NAMES = listOf("You", "Didi", "Bhai", "Mama")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        window.statusBarColor = C.BG
        window.navigationBarColor = C.BG
        val sv = ScrollView(this)
        sv.setBackgroundColor(C.BG)
        col = vbox()
        col.setPadding(dp(12), dp(28), dp(12), dp(24))
        sv.addView(col)
        setContentView(sv)
        menu()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (game != null) AlertDialog.Builder(this).setTitle("Leave this trek?").setPositiveButton("Leave") { _, _ -> game = null; menu() }
            .setNegativeButton("Keep playing", null).show()
        else super.onBackPressed()
    }

    // ===================================================================== menu

    private fun menu() {
        game = null
        col.removeAllViews()
        col.addView(label("यात्रा", 40f, C.ACCENT, true).apply { gravity = Gravity.CENTER })
        col.addView(label("Yogi Yatra · Kathmandu to Everest Base Camp", 15f, C.SUB).apply { gravity = Gravity.CENTER })
        col.addView(label("🏯 ➜ 🛶 ➜ 🙏 ➜ 🏔 ➜ 🏁", 26f).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10)) })

        val c = card()
        c.addView(label("Trekkers", 15f, C.SUB, true))
        val cr = hbox()
        for (n in 2..4) cr.addView(chip("$n players", n == count) { count = n; menu() })
        c.addView(cr.lin(t = dp(6)))
        for (i in 0 until count) {
            val r = hbox()
            r.setPadding(0, dp(6), 0, dp(6))
            r.addView(label("●", 26f, Game.COLORS[i]).lin(WRAP, WRAP, r = dp(10)))
            r.addView(label(NAMES[i], 17f, C.TEXT, true).lin(0, WRAP, 1f))
            r.addView(chip("🧑 Person", !bots[i]) { bots[i] = false; menu() })
            r.addView(chip("📱 Phone", bots[i]) { bots[i] = true; menu() })
            c.addView(r)
        }
        col.addView(c)
        col.addView(button("🥾  Start the trek") { start() }.lin(l = dp(14), r = dp(14), t = dp(6)))
        col.addView(button("📜  How to play", C.CARD2, C.TEXT) { rules() }.lin(l = dp(14), r = dp(14), t = dp(10)))
        val st = card()
        st.addView(label("Summits: you ${Store.int("wins", 0)} · phone ${Store.int("losses", 0)}", 15f, C.TEXT))
        col.addView(st)
    }

    private fun rules() {
        AlertDialog.Builder(this).setTitle("How to play").setMessage(
            "Race from Kathmandu to Everest Base Camp. The first to arrive wins!\n\n" +
                "Each turn choose:\n🚶 Walk: roll one die, uses 1 energy\n🚌 Bus: roll two dice, Rs 400 (only on the road below Muktinath, square 21)\n😴 Rest: +3 energy\n\n" +
                "You start with Rs 5000 and 10 energy.\n\n" +
                "☕ Teahouse: Rs 300 for +3 energy\n❄ Altitude: −3 energy (−1 with Diamox). Below zero = rescued 5 squares down!\n" +
                "🌧 Storm: −2 energy unless you have a down jacket\n⛰ Landslide: back 3\n🐃 Yak jam: miss a turn\n" +
                "🎉 Festival: every trekker gives you Rs 200 tika money\n🛕 Blessing: a lucky surprise\n🛍 Shop: down jacket, Diamox, snacks\n" +
                "📜 Permit office: Rs 1000\n🪂 Zipline: +4\n🚁 Helipad: fly 6 ahead for Rs 1500\n\nTip: rest before the high passes!")
            .setPositiveButton("Let's go", null).show()
    }

    // ===================================================================== game

    private fun start() {
        game = Game((0 until count).map { Player(NAMES[it], Game.COLORS[it], bots[it]) })
        busy = false
        draw()
        next()
    }

    private lateinit var board: BoardView

    private fun draw(dice: List<Int> = emptyList()) {
        val g = game ?: return
        col.removeAllViews()
        val p = g.cur
        // who is playing
        val top = card(0xFF2A1D14.toInt())
        val tr = hbox()
        tr.addView(label("●", 28f, p.color).lin(WRAP, WRAP, r = dp(10)))
        tr.addView(label(if (g.winner != null) "🏁 ${g.winner?.name} wins!" else "${p.name}'s turn" + if (p.bot) " 📱" else "", 20f, C.TEXT, true).lin(0, WRAP, 1f))
        if (dice.isNotEmpty()) tr.addView(label("🎲 " + dice.joinToString(" + "), 20f, C.ACCENT, true))
        top.addView(tr)
        val stats = hbox()
        for (pl in g.players) {
            val s = vbox()
            s.setPadding(dp(8), dp(6), dp(8), dp(6))
            s.background = rounded(if (pl === p && g.winner == null) 0xFF3A2A1D.toInt() else 0x00000000, dpf(12f))
            s.addView(label("● ${pl.name}", 13f, pl.color, true))
            s.addView(label("Rs ${pl.money}", 13f, C.TEXT))
            s.addView(label("⚡ ${pl.energy}  ·  ${pl.pos + 1}/40", 13f, C.TEXT))
            s.addView(label((if (pl.jacket) "🧥" else "") + (if (pl.diamox) "💊" else "") + (if (pl.permit) "📜" else ""), 13f, C.TEXT))
            stats.addView(s)
        }
        top.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(stats) }.lin(t = dp(6)))
        col.addView(top)
        // actions
        if (g.winner == null && !p.bot && g.pending == null) {
            val a = hbox()
            a.setPadding(dp(10), dp(4), dp(10), dp(4))
            fun act(t: String, enabled: Boolean, f: () -> Unit) = a.addView(button(t, if (enabled) C.ACCENT else C.CARD2, if (enabled) Color.BLACK else C.SUB) {
                if (enabled && !busy) f()
            }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
            act("🚶 Walk", g.canWalk()) { val d = g.walk(); after(d) }
            act("🚌 Bus", g.canBus()) { val d = g.bus(); after(d) }
            act("😴 Rest", true) { g.rest(); after(emptyList()) }
            col.addView(a)
        }
        if (g.winner != null) {
            col.addView(button("🔁  Play again") { start() }.lin(l = dp(14), r = dp(14), t = dp(6)))
            col.addView(button("🏠  Menu", C.CARD2, C.TEXT) { menu() }.lin(l = dp(14), r = dp(14), t = dp(8)))
        }
        // what happened
        val lg = card()
        for (line in g.log.take(4)) lg.addView(label(line, 14f, C.TEXT).lin(b = dp(2)))
        if (g.log.isEmpty()) lg.addView(label("🥾 Namaste! The trek begins in Kathmandu.", 14f, C.TEXT))
        col.addView(lg)
        board = BoardView(this)
        board.game = g
        col.addView(board, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(4), dp(6), dp(4), 0) })
    }

    /** after a move: show it, handle shops/helipads, then the next player */
    private fun after(dice: List<Int>) {
        val g = game ?: return
        col.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        draw(dice)
        if (g.winner != null) { finish(g); return }
        if (g.pending != null) { pending(); return }
        next()
    }

    private fun next() {
        val g = game ?: return
        if (g.winner != null) return
        if (g.cur.bot) {
            busy = true
            h.postDelayed({
                if (game !== g) return@postDelayed
                busy = false
                val d = when (g.botChoice()) {
                    "bus" -> g.bus()
                    "rest" -> { g.rest(); emptyList() }
                    else -> if (g.canWalk()) g.walk() else { g.rest(); emptyList() }
                }
                if (g.pending != null) g.botPending()
                after(d)
            }, 1100)
        }
    }

    private fun pending() {
        val g = game ?: return
        val p = g.cur
        if (p.bot) { g.botPending(); after(emptyList()); return }
        when (g.pending) {
            Sq.SHOP -> {
                val sq = Game.BOARD[p.pos]
                val items = arrayOf("🧥 Down jacket · Rs 800" + if (p.jacket) " (have)" else "", "💊 Diamox · Rs 500" + if (p.diamox) " (have)" else "",
                    "🍫 Snacks (+4 energy) · Rs 300")
                AlertDialog.Builder(this).setTitle("🛍 ${sq.name} shop · you have Rs ${p.money}")
                    .setItems(items) { _, w -> g.buy(listOf("jacket", "diamox", "food")[w]); g.closeShop(); after(emptyList()) }
                    .setNegativeButton("Nothing, thanks") { _, _ -> g.closeShop(); after(emptyList()) }
                    .setCancelable(false).show()
            }
            Sq.HELI -> AlertDialog.Builder(this).setTitle("🚁 Helipad").setMessage("Fly 6 squares ahead for Rs 1500? You have Rs ${p.money}.")
                .setPositiveButton("Fly") { _, _ -> g.heli(true); after(emptyList()) }
                .setNegativeButton("Keep walking") { _, _ -> g.heli(false); after(emptyList()) }
                .setCancelable(false).show()
            else -> next()
        }
    }

    private fun finish(g: Game) {
        val w = g.winner ?: return
        val humans = g.players.count { !it.bot }
        if (humans >= 1 && g.players.any { it.bot }) {
            if (!w.bot) Store.setInt("wins", Store.int("wins", 0) + 1) else Store.setInt("losses", Store.int("losses", 0) + 1)
        }
        AlertDialog.Builder(this).setTitle("🏁 ${w.name} reached Everest Base Camp!")
            .setMessage(if (!w.bot) "🎉 Congratulations! Namaste from the top of the world." else "The phone was faster this time. Try again!")
            .setPositiveButton("Play again") { _, _ -> start() }.setNegativeButton("Menu") { _, _ -> menu() }.show()
    }

    private fun button(s: String, color: Int = C.ACCENT, textColor: Int = Color.BLACK, f: () -> Unit): TextView =
        label(s, 16f, textColor, true).apply {
            gravity = Gravity.CENTER
            background = ripple(color, 16f)
            setPadding(dp(10), dp(12), dp(10), dp(12))
            setOnClickListener { f() }
        }
}
