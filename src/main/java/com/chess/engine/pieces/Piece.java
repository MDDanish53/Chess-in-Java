package com.chess.engine.pieces;

import com.chess.engine.Alliance;
import com.chess.engine.board.Board;
import com.chess.engine.board.Move;

import java.util.List;

public abstract class Piece {

    protected final int piecePositiion;
    protected final Alliance pieceAlliance;

    Piece(final int piecePositiion, final Alliance pieceAlliance) {
        this.piecePositiion = piecePositiion;
        this.pieceAlliance = pieceAlliance;
    }

    public abstract List<Move> calculateLegalMoves(final Board board);

}
