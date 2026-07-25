package com.example.uttt

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

private object Palette {
    val bg = Color.parseColor("#101820")
    val panel = Color.parseColor("#1A2634")
    val grid = Color.parseColor("#2B3A4C")
    val gridBold = Color.parseColor("#61748C")
    val x = Color.parseColor("#FF8A6B")
    val o = Color.parseColor("#4FD1C5")
    val text = Color.parseColor("#E8EEF4")
    val muted = Color.parseColor("#8A9BB0")
}

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Palette.bg)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        val status = TextView(this).apply {
            textSize = 19f
            setTextColor(Palette.text)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(4))
        }

        val hint = TextView(this).apply {
            textSize = 13f
            setTextColor(Palette.muted)
            gravity = Gravity.CENTER
            text = "밝게 표시된 보드에만 둘 수 있습니다"
            setPadding(0, 0, 0, dp(10))
        }

        val game = GameView(this) { status.text = it }

        val reset = Button(this).apply {
            text = "새 게임"
            setOnClickListener { game.reset() }
        }

        root.addView(status, wide())
        root.addView(hint, wide())
        root.addView(
            game,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )
        root.addView(reset, wide())

        setContentView(root)
    }

    private fun wide() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

class GameView(
    context: Context,
    private val onStatus: (String) -> Unit
) : View(context) {

    // 0 = empty, 1 = X, 2 = O
    private val cells = IntArray(81)

    // 0 = still open, 1 = X won, 2 = O won, 3 = drawn
    private val boards = IntArray(9)

    private var active = -1   // -1 means "play anywhere"
    private var turn = 1
    private var winner = 0    // 0 none, 1 X, 2 O, 3 draw

    private var side = 0f
    private var offX = 0f
    private var offY = 0f

    private val thin = stroke(Palette.grid)
    private val bold = stroke(Palette.gridBold)
    private val small = stroke(Palette.x).apply { strokeCap = Paint.Cap.ROUND }
    private val large = stroke(Palette.x).apply { strokeCap = Paint.Cap.ROUND }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private fun stroke(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c
        style = Paint.Style.STROKE
    }

    init {
        updateStatus()
    }

    fun reset() {
        cells.fill(0)
        boards.fill(0)
        active = -1
        turn = 1
        winner = 0
        invalidate()
        updateStatus()
    }

    override fun onDraw(canvas: Canvas) {
        side = minOf(width, height).toFloat()
        offX = (width - side) / 2f
        offY = (height - side) / 2f
        val u = side / 9f

        thin.strokeWidth = maxOf(1f, u * 0.02f)
        bold.strokeWidth = u * 0.07f
        small.strokeWidth = u * 0.11f
        large.strokeWidth = u * 0.20f

        // Light up the boards that are legal right now
        if (winner == 0) {
            fill.color = Palette.panel
            for (b in 0 until 9) {
                if (boards[b] != 0) continue
                if (active != -1 && active != b) continue
                val l = offX + (b % 3) * u * 3
                val t = offY + (b / 3) * u * 3
                canvas.drawRect(l, t, l + u * 3, t + u * 3, fill)
            }
        }

        for (i in 0..9) {
            val p = i * u
            canvas.drawLine(offX + p, offY, offX + p, offY + side, thin)
            canvas.drawLine(offX, offY + p, offX + side, offY + p, thin)
        }
        for (i in 0..3) {
            val p = i * u * 3
            canvas.drawLine(offX + p, offY, offX + p, offY + side, bold)
            canvas.drawLine(offX, offY + p, offX + side, offY + p, bold)
        }

        // Individual moves, hidden once a board is decided
        for (b in 0 until 9) {
            if (boards[b] != 0) continue
            for (c in 0 until 9) {
                val v = cells[b * 9 + c]
                if (v == 0) continue
                val cx = offX + ((b % 3) * 3 + (c % 3)) * u + u / 2
                val cy = offY + ((b / 3) * 3 + (c / 3)) * u + u / 2
                small.color = if (v == 1) Palette.x else Palette.o
                drawMark(canvas, v, cx, cy, u * 0.28f, small)
            }
        }

        // Decided boards get one oversized mark
        for (b in 0 until 9) {
            val s = boards[b]
            if (s == 0) continue
            val cx = offX + (b % 3) * u * 3 + u * 1.5f
            val cy = offY + (b / 3) * u * 3 + u * 1.5f
            if (s == 3) {
                fill.color = Palette.grid
                canvas.drawCircle(cx, cy, u * 0.22f, fill)
            } else {
                large.color = if (s == 1) Palette.x else Palette.o
                drawMark(canvas, s, cx, cy, u * 1.0f, large)
            }
        }
    }

    private fun drawMark(canvas: Canvas, v: Int, cx: Float, cy: Float, r: Float, p: Paint) {
        if (v == 1) {
            canvas.drawLine(cx - r, cy - r, cx + r, cy + r, p)
            canvas.drawLine(cx + r, cy - r, cx - r, cy + r, p)
        } else {
            canvas.drawCircle(cx, cy, r, p)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return true
        if (winner != 0 || side <= 0f) return true

        val u = side / 9f
        val col = ((event.x - offX) / u).toInt()
        val row = ((event.y - offY) / u).toInt()
        if (col !in 0..8 || row !in 0..8) return true

        play((row / 3) * 3 + (col / 3), (row % 3) * 3 + (col % 3))
        performClick()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun play(b: Int, c: Int) {
        if (boards[b] != 0) return
        if (active != -1 && active != b) return
        if (cells[b * 9 + c] != 0) return

        cells[b * 9 + c] = turn

        val won = lineWinner { i -> cells[b * 9 + i] }
        boards[b] = when {
            won != 0 -> won
            (0 until 9).all { cells[b * 9 + it] != 0 } -> 3
            else -> 0
        }

        val bigWin = lineWinner { i -> if (boards[i] == 3) 0 else boards[i] }
        winner = when {
            bigWin != 0 -> bigWin
            boards.all { it != 0 } -> 3
            else -> 0
        }

        // The cell you played sends your opponent to the matching board
        active = if (boards[c] != 0) -1 else c
        turn = if (turn == 1) 2 else 1

        invalidate()
        updateStatus()
    }

    private fun lineWinner(at: (Int) -> Int): Int {
        for (l in LINES) {
            val a = at(l[0])
            if (a != 0 && a == at(l[1]) && a == at(l[2])) return a
        }
        return 0
    }

    private fun updateStatus() {
        onStatus(
            when (winner) {
                1 -> "X 승리"
                2 -> "O 승리"
                3 -> "무승부"
                else -> {
                    val who = if (turn == 1) "X" else "O"
                    val where = if (active == -1) "아무 보드나" else "${active + 1}번 보드"
                    "$who 차례 · $where"
                }
            }
        )
    }

    companion object {
        private val LINES = arrayOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
            intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
            intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
        )
    }
}
