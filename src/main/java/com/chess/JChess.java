package com.chess;

import com.chess.engine.board.Board;
import com.chess.gui.Table;

public class JChess {

    public static void main(String args[]) {
        System.setProperty("sun.java2d.uiScale", "1.0");
        Board board = Board.createStandardBoard();
        System.out.println(board);

        Table table = new Table();
    }

}
