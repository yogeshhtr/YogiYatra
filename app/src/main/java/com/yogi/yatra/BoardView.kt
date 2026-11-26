package com.yogi.yatra

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View

/** The trail: 40 squares winding up from Kathmandu (bottom) to Everest Base Camp (top). */
class BoardView(ctx: Context) : View(ctx) {
    var game: Game? = null
    private val d = resources.displayMetrics.density
    private val bg = Paint()
    private val cell = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trail = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0x88FFFFFF.toInt(); strokeCap = Paint.Cap.ROUND }
    private val emoji = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = 0xFF3A2A1A.toInt() }
    private val token = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val COLS = 5
    private val ROWS = 8

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        setMeasuredDimension(width, (width * 1.45f).toInt())
    }

    private fun cw() = width / COLS.toFloat()
    private fun ch() = height / ROWS.toFloat()
    private fun cx(i: Int): Float { val r = i / COLS; val c = if (r % 2 == 0) i % COLS else COLS - 1 - i % COLS; return c * cw() + cw() / 2 }
    private fun cy(i: Int): Float = height - (i / COLS) * ch() - ch() / 2

    private fun colorOf(k: Sq): Int = when (k) {
        Sq.START, Sq.GOAL -> 0xFFFFD54F.toInt()
        Sq.TEA, Sq.REST -> 0xFFFFE0B2.toInt()
        Sq.FEST, Sq.BLESS -> 0xFFF8BBD0.toInt()
        Sq.SHOP, Sq.PERMIT -> 0xFFC8E6C9.toInt()
        Sq.ALT, Sq.STORM -> 0xFFE3F2FD.toInt()
        Sq.SLIDE, Sq.YAK -> 0xFFD7CCC8.toInt()
        Sq.BUS, Sq.ZIP, Sq.HELI -> 0xFFB3E5FC.toInt()
    }

    override fun onDraw(c: Canvas) {
        val g = game ?: return
        // sky at the top, green valley at the bottom
        bg.shader = LinearGradient(0f, 0f, 0f, height.toFloat(),
            intArrayOf(0xFFB0C4DE.toInt(), 0xFF6D8FB3.toInt(), 0xFF5E8C4A.toInt(), 0xFF3E6B2F.toInt()), floatArrayOf(0f, 0.35f, 0.7f, 1f), Shader.TileMode.CLAMP)
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        c.drawRoundRect(rect, 18 * d, 18 * d, bg)
        // the trail
        trail.strokeWidth = 6 * d
        val path = Path()
        for (i in 0..Game.LAST) if (i == 0) path.moveTo(cx(i), cy(i)) else path.lineTo(cx(i), cy(i))
        c.drawPath(path, trail)
        val pad = 4 * d
        for (i in 0..Game.LAST) {
            val sq = Game.BOARD[i]
            val x = cx(i); val y = cy(i)
            rect.set(x - cw() / 2 + pad, y - ch() / 2 + pad, x + cw() / 2 - pad, y + ch() / 2 - pad)
            cell.color = colorOf(sq.kind)
            c.drawRoundRect(rect, 12 * d, 12 * d, cell)
            emoji.textSize = ch() * 0.34f
            c.drawText(sq.kind.emoji, x, y + ch() * 0.02f, emoji)
            small.textSize = (ch() * 0.15f).coerceAtMost(cw() * 0.16f)
            val name = if (sq.name.length > 11) sq.name.substring(0, 10) + "…" else sq.name
            c.drawText(name, x, y + ch() * 0.33f, small)
            small.textSize = ch() * 0.12f
            small.textAlign = Paint.Align.LEFT
            c.drawText((i + 1).toString(), rect.left + 4 * d, rect.top + small.textSize + 2 * d, small)
            small.textAlign = Paint.Align.CENTER
        }
        // trekkers
        val r = minOf(cw(), ch()) * 0.15f
        for ((pi, p) in g.players.withIndex()) {
            val ox = if (pi % 2 == 0) -r * 1.1f else r * 1.1f
            val oy = if (pi < 2) -r * 1.6f else -r * 0.2f
            val x = cx(p.pos) + ox
            val y = cy(p.pos) + oy - ch() * 0.05f
            token.color = 0x66000000
            c.drawCircle(x + 1.5f * d, y + 2 * d, r, token)
            token.color = p.color
            c.drawCircle(x, y, r, token)
            token.style = Paint.Style.STROKE
            token.strokeWidth = if (pi == g.turn && g.winner == null) 3 * d else 1.5f * d
            token.color = Color.WHITE
            c.drawCircle(x, y, r, token)
            token.style = Paint.Style.FILL
        }
    }
}
