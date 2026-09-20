package com.chess.gui;

import com.chess.engine.board.Board;
import com.chess.engine.board.Move;
import com.chess.gui.Table.MoveLog;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class GameHistoryPanel extends JPanel {

    private final DataModel model;
    private final JScrollPane scrollPane;
    private final JTable table;

    private static final Color PANEL_BG = new Color(24, 27, 32);
    private static final Color TABLE_BG = new Color(30, 34, 40);
    private static final Color HEADER_BG = new Color(42, 47, 55);
    private static final Color GRID_COLOR = new Color(55, 60, 68);
    private static final Color TEXT_COLOR = new Color(235, 238, 242);

    GameHistoryPanel() {

        setLayout(new BorderLayout());
        setBackground(PANEL_BG);
        setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 8));

        model = new DataModel();

        table = new JTable(model);

        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setForeground(TEXT_COLOR);
        table.setBackground(TABLE_BG);
        table.setGridColor(GRID_COLOR);
        table.setShowGrid(true);
        table.setIntercellSpacing(new Dimension(1, 1));

        table.setFocusable(false);
        table.setRowSelectionAllowed(false);
        table.setCellSelectionEnabled(false);

        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Header
        table.getTableHeader().setFont(
                new Font("Segoe UI", Font.BOLD, 13)
        );

        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setBackground(HEADER_BG);
        table.getTableHeader().setPreferredSize(
                new Dimension(0, 34)
        );

        table.getTableHeader().setReorderingAllowed(false);

        // Center text in cells
        DefaultTableCellRenderer renderer =
                new DefaultTableCellRenderer();

        renderer.setHorizontalAlignment(SwingConstants.CENTER);
        renderer.setForeground(TEXT_COLOR);
        renderer.setBackground(TABLE_BG);

        table.setDefaultRenderer(Object.class, renderer);

        scrollPane = new JScrollPane(table);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(
                        new Color(65, 70, 78),
                        1
                )
        );

        scrollPane.getViewport().setBackground(TABLE_BG);

        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
    }

    void redo(final Board board, final MoveLog moveHistory) {

        int currentRow = 0;

        model.clear();

        for (final Move move : moveHistory.getMoves()) {

            final String moveText = move.toString();

            if (move.getMovedPiece().getPieceAlliance().isWhite()) {

                model.setValueAt(
                        moveText,
                        currentRow,
                        0
                );

            } else if (move.getMovedPiece().getPieceAlliance().isBlack()) {

                model.setValueAt(
                        moveText,
                        currentRow,
                        1
                );

                currentRow++;
            }
        }

        if (moveHistory.getMoves().size() > 0) {

            final Move lastMove =
                    moveHistory.getMoves()
                            .get(moveHistory.size() - 1);

            final String moveText = lastMove.toString();

            if (lastMove.getMovedPiece()
                    .getPieceAlliance()
                    .isWhite()) {

                model.setValueAt(
                        moveText + calculateCheckAndCheckMateHash(board),
                        currentRow,
                        0
                );

            } else if (lastMove.getMovedPiece()
                    .getPieceAlliance()
                    .isBlack()) {

                model.setValueAt(
                        moveText + calculateCheckAndCheckMateHash(board),
                        currentRow - 1,
                        1
                );
            }
        }

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical =
                    scrollPane.getVerticalScrollBar();

            vertical.setValue(vertical.getMaximum());
        });
    }

    private String calculateCheckAndCheckMateHash(
            final Board board) {

        if (board.currentPlayer().isInCheckMate()) {
            return "#";
        }

        if (board.currentPlayer().isInCheck()) {
            return "+";
        }

        return "";
    }

    private static class DataModel extends DefaultTableModel {

        private final List<Row> values;

        private static final String[] NAMES = {
                "White",
                "Black"
        };

        DataModel() {
            values = new ArrayList<>();
        }

        public void clear() {
            values.clear();
            setRowCount(0);
        }

        @Override
        public int getRowCount() {
            if (values == null) {
                return 0;
            }

            return values.size();
        }

        @Override
        public int getColumnCount() {
            return NAMES.length;
        }

        @Override
        public Object getValueAt(
                final int row,
                final int column) {

            final Row currentRow = values.get(row);

            if (column == 0) {
                return currentRow.getWhiteMove();
            }

            if (column == 1) {
                return currentRow.getBlackMove();
            }

            return null;
        }

        @Override
        public void setValueAt(
                final Object aValue,
                final int row,
                final int column) {

            final Row currentRow;

            if (values.size() <= row) {
                currentRow = new Row();
                values.add(currentRow);
            } else {
                currentRow = values.get(row);
            }

            if (column == 0) {

                currentRow.setWhiteMove(
                        (String) aValue
                );

                fireTableRowsInserted(row, row);

            } else if (column == 1) {

                currentRow.setBlackMove(
                        (String) aValue
                );

                fireTableCellUpdated(row, column);
            }
        }

        @Override
        public Class<?> getColumnClass(
                final int column) {

            return String.class;
        }

        @Override
        public String getColumnName(
                final int column) {

            return NAMES[column];
        }

        @Override
        public boolean isCellEditable(
                int row,
                int column) {

            return false;
        }
    }

    private static class Row {

        private String whiteMove;
        private String blackMove;

        public String getWhiteMove() {
            return whiteMove;
        }

        public String getBlackMove() {
            return blackMove;
        }

        public void setWhiteMove(String move) {
            whiteMove = move;
        }

        public void setBlackMove(String move) {
            blackMove = move;
        }
    }
}