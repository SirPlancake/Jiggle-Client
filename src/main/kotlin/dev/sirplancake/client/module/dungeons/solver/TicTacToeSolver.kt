package dev.sirplancake.client.module.dungeons.solver;

object TicTacToeSolver {
    private const val WIN: Int = 1;
    private const val DRAW: Int = 0;
    private const val LOSS: Int = -1;
    private val LINES: List<IntArray> = listOf(
        intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
        intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
        intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
    );

    fun BestMoves(Cells: IntArray): List<Int> {
        val Player: Int = TicTacToeBoard.CIRCLE;
        if (!PlayerTurn(Cells) || Winner(Cells) != TicTacToeBoard.EMPTY) return listOf();
        val Outcomes: Map<Int, Int> = Empty(Cells).associateWith {
            Move: Int -> Outcome(Play(Cells, Move, Player), Player, Opponent(Player));
        };
        val Best: Int = Outcomes.values.maxOrNull() ?: return listOf();
        return Outcomes.filterValues {
            Value: Int -> Value == Best;
        }.keys.toList();
    }

    private fun PlayerTurn(Cells: IntArray): Boolean {
        val Crosses: Int = Cells.count {
            Cell: Int -> Cell == TicTacToeBoard.CROSS;
        };
        val Circles: Int = Cells.count {
            Cell: Int -> Cell == TicTacToeBoard.CIRCLE;
        };
        return Crosses == Circles + 1;
    }

    private fun Outcome(Cells: IntArray, Player: Int, Turn: Int): Int {
        val Winner: Int = Winner(Cells);
        if (Winner != TicTacToeBoard.EMPTY) return if (Winner == Player) WIN else LOSS;
        val Moves: List<Int> = Empty(Cells);
        if (Moves.isEmpty()) return DRAW;
        val Results: List<Int> = Moves.map {
            Move: Int -> Outcome(Play(Cells, Move, Turn), Player, Opponent(Turn));
        };
        return if (Turn == Player) Results.max() else Results.min();
    }

    private fun Winner(Cells: IntArray): Int {
        val Line: IntArray = LINES.firstOrNull {
            Line: IntArray -> Cells[Line[0]] != TicTacToeBoard.EMPTY && Cells[Line[0]] == Cells[Line[1]] && Cells[Line[1]] == Cells[Line[2]];
        } ?: return TicTacToeBoard.EMPTY;
        return Cells[Line[0]];
    }

    private fun Empty(Cells: IntArray): List<Int> {
        return Cells.indices.filter {
            Index: Int -> Cells[Index] == TicTacToeBoard.EMPTY;
        };
    }

    private fun Play(Cells: IntArray, Move: Int, Mark: Int): IntArray {
        val Next: IntArray = Cells.copyOf();
        Next[Move] = Mark;
        return Next;
    }

    private fun Opponent(Mark: Int): Int {
        return if (Mark == TicTacToeBoard.CROSS) TicTacToeBoard.CIRCLE else TicTacToeBoard.CROSS;
    }
}
