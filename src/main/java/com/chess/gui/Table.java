package com.chess.gui;

import com.chess.engine.board.Board;
import com.chess.engine.board.BoardUtils;
import com.chess.engine.board.Move;
import com.chess.engine.board.Tile;
import com.chess.engine.pieces.Piece;
import com.chess.engine.player.MoveTransition;
import com.chess.engine.player.ai.MiniMax;
import com.chess.engine.player.ai.MoveStrategy;
import com.google.common.collect.Lists;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

import static javax.swing.SwingUtilities.isLeftMouseButton;
import static javax.swing.SwingUtilities.isRightMouseButton;

public class Table extends Observable {

    private final JFrame gameFrame;
    private final GameHistoryPanel gameHistoryPanel;
    private final TakenPiecesPanel takenPiecesPanel;
    private final BoardPanel boardPanel;
    private final MoveLog moveLog;
    private final GameSetup gameSetup;
    private Board chessBoard;
    private Tile sourceTile;
    private Tile destinationTile;
    private Piece humanMovedPiece;
    private BoardDirection boardDirection;

    private Move computerMove;
    private boolean aiThinking = false;

    private boolean highlightLegalMoves;

    private final static Dimension OUTER_FRAME_DIMENSION =
            new Dimension(1000, 700);

    private final static Dimension TILE_PANEL_DIMENSION =
            new Dimension(10, 10);

    // Path set to art/neo/
    private static String defaultPieceImagesPath = "art/simple/";

    private final Color lightTileColor = Color.decode("#FFFACD");
    private final Color darkTileColor = Color.decode("#593E1A");

    private static final Table INSTANCE = new Table();

    private Table() {
        this.gameFrame = new JFrame("JChess");
        this.gameFrame.setLayout(new BorderLayout());

        final JMenuBar tableMenuBar = createTableMenuBar();
        this.gameFrame.setJMenuBar(tableMenuBar);

        this.gameFrame.setSize(OUTER_FRAME_DIMENSION);

        this.chessBoard = Board.createStandardBoard();
        this.gameHistoryPanel = new GameHistoryPanel();
        this.takenPiecesPanel = new TakenPiecesPanel();
        this.boardPanel = new BoardPanel();
        this.moveLog = new MoveLog();

        addObserver(new TableGameAIWatcher());

        this.gameSetup = new GameSetup(this.gameFrame, true);
        this.boardDirection = BoardDirection.NORMAL;
        this.highlightLegalMoves = false;

        // Dynamic layout
        JPanel contentPanel = new JPanel(new BoardLayout());

        contentPanel.add(takenPiecesPanel);
        contentPanel.add(boardPanel);
        contentPanel.add(gameHistoryPanel);

        this.gameFrame.add(contentPanel, BorderLayout.CENTER);

        this.gameFrame.setVisible(true);
    }

    public static Table get() {
        return INSTANCE;
    }

    public void show() {
        Table.get().getMoveLog().clear();
        Table.get().getGameHistoryPanel().redo(chessBoard, Table.get().getMoveLog());
        Table.get().getTakenPiecesPanel().redo(Table.get().getMoveLog());
        Table.get().getBoardPanel().drawBoard(Table.get().getGameBoard());
    }

    public GameSetup getGameSetup() {
        return this.gameSetup;
    }

    private Board getGameBoard() {
        return this.chessBoard;
    }

    private static class BoardLayout implements LayoutManager {

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return new Dimension(1000, 700);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(500, 500);
        }

        @Override
        public void layoutContainer(Container parent) {

            int width = parent.getWidth();
            int height = parent.getHeight();

            // Board must always take the full available height
            int boardSize = height;

            // Width left after giving full height to square board
            int remainingWidth = width - boardSize;

            // Remaining space is shared by left and right panels
            int leftWidth = remainingWidth / 2;
            int rightWidth = remainingWidth - leftWidth;

            Component leftPanel = parent.getComponent(0);
            Component board = parent.getComponent(1);
            Component rightPanel = parent.getComponent(2);

            // LEFT PANEL
            leftPanel.setBounds(
                    0,
                    0,
                    leftWidth,
                    height
            );

            // BOARD
            board.setBounds(
                    leftWidth,
                    0,
                    boardSize,
                    boardSize
            );

            // RIGHT PANEL
            rightPanel.setBounds(
                    leftWidth + boardSize,
                    0,
                    rightWidth,
                    height
            );
        }
    }

    private void showGameOverDialog(String message) {

        final JDialog dialog = new JDialog(gameFrame, "Game Over", true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.setSize(350, 180);
        dialog.setLocationRelativeTo(gameFrame);
        dialog.setResizable(false);

        JLabel messageLabel = new JLabel(
                "<html><center>" +
                        message.replace("\n", "<br>") +
                        "</center></html>",
                SwingConstants.CENTER
        );

        dialog.add(messageLabel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel();

        JButton playAgainButton = new JButton("Play Again");
        JButton exitButton = new JButton("Exit");

        buttonPanel.add(playAgainButton);
        buttonPanel.add(exitButton);

        dialog.add(buttonPanel, BorderLayout.SOUTH);

        playAgainButton.addActionListener(e -> {
            dialog.dispose();
            restartGame();
        });

        exitButton.addActionListener(e -> {
            dialog.dispose();
            gameFrame.dispose();
        });

        dialog.setVisible(true);
    }

    private void restartGame() {

        this.chessBoard = Board.createStandardBoard();

        this.moveLog.clear();

        this.sourceTile = null;
        this.destinationTile = null;
        this.humanMovedPiece = null;
        this.computerMove = null;
        this.aiThinking = false;

        this.gameHistoryPanel.redo(
                this.chessBoard,
                this.moveLog
        );

        this.takenPiecesPanel.redo(
                this.moveLog
        );

        this.boardPanel.drawBoard(
                this.chessBoard
        );
    }

    private JMenuBar createTableMenuBar() {
        final JMenuBar tableMenuBar = new JMenuBar();
        tableMenuBar.add(createFileMenu());
        tableMenuBar.add(createPreferencesMenu());
        tableMenuBar.add(createOptionsMenu());
        return tableMenuBar;
    }

    private JMenu createFileMenu() {
        final JMenu fileMenu = new JMenu("File");
        final JMenuItem openPGN = new JMenuItem("Load PGN File");
        openPGN.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                System.out.println("Open up that pgn file");
            }
        });
        fileMenu.add(openPGN);

        final JMenuItem exitMenuItem = new JMenuItem("Exit");
        exitMenuItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                System.exit(0);
            }
        });
        fileMenu.add(exitMenuItem);
        return fileMenu;
    }

    private JMenu createPreferencesMenu() {
        final JMenu preferencesMenu = new JMenu("Preferences");
        final JMenuItem flipBoardMenuItem = new JMenuItem("Flip Board");
        flipBoardMenuItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                boardDirection = boardDirection.opposite();
                boardPanel.drawBoard(chessBoard);
            }
        });
        preferencesMenu.add(flipBoardMenuItem);
        preferencesMenu.addSeparator();
        final JCheckBoxMenuItem legalMoveHighlighterCheckbox = new JCheckBoxMenuItem("Highlight Legal Moves", false);
        legalMoveHighlighterCheckbox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                highlightLegalMoves = legalMoveHighlighterCheckbox.isSelected();
                boardPanel.drawBoard(chessBoard);
            }
        });
        preferencesMenu.add(legalMoveHighlighterCheckbox);
        return preferencesMenu;
    }

    private JMenu createOptionsMenu() {

        final JMenu optionsMenu = new JMenu("Options");

        final JMenuItem setupGameMenuItem = new JMenuItem("Setup Game");
        setupGameMenuItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Table.get().getGameSetup().promptUser();
                Table.get().setupUpdate(Table.get().getGameSetup());
            }
        });
        optionsMenu.add(setupGameMenuItem);
        return optionsMenu;
    }

    public void setupUpdate(final GameSetup gameSetup) {
        setChanged();
        notifyObservers(gameSetup);
    }

    private static class TableGameAIWatcher implements Observer {

        @Override
        public void update(final Observable o, final Object arg) {
            if(Table.get().getGameSetup().isAIPlayer(Table.get().getGameBoard().currentPlayer()) &&
                    !Table.get().getGameBoard().currentPlayer().isInCheckMate() &&
                    !Table.get().getGameBoard().currentPlayer().isInStaleMate() &&
                    !Table.get().aiThinking) {

                Table.get().aiThinking = true;
                final AIThinkTank thinkTank = new AIThinkTank();
                thinkTank.execute();
            }
        }
    }

    public void updateGameBoard(final Board board) {
        this.chessBoard = board;
    }

    public void updateComputerMove(final Move move) {
        this.computerMove = move;
    }

    private MoveLog getMoveLog() {
        return this.moveLog;
    }

    private GameHistoryPanel getGameHistoryPanel() {
        return this.gameHistoryPanel;
    }

    private TakenPiecesPanel getTakenPiecesPanel() {
        return this.takenPiecesPanel;
    }

    private BoardPanel getBoardPanel() {
        return this.boardPanel;
    }

    private void moveMadeUpdate(final PlayerType playerType) {
        setChanged();
        notifyObservers();
    }

    private void playMoveSound() {
        try {
            AudioInputStream audioInputStream =
                    AudioSystem.getAudioInputStream(
                            new File("art/sounds/move.wav")
                    );

            Clip clip = AudioSystem.getClip();
            clip.open(audioInputStream);
            clip.start();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void checkGameOver() {

        if (chessBoard.currentPlayer().isInCheckMate()) {

            String winner = chessBoard.currentPlayer()
                    .getOpponent()
                    .getAlliance()
                    .toString();

            SwingUtilities.invokeLater(() -> {
                showGameOverDialog(
                        "Checkmate!\n" +
                                winner + " wins!"
                );
            });

        } else if (chessBoard.currentPlayer().isInStaleMate()) {

            SwingUtilities.invokeLater(() -> {
                showGameOverDialog(
                        "Stalemate!\n" +
                                "The game is a draw."
                );
            });
        }
    }

    private static class AIThinkTank extends SwingWorker<Move, String> {

        private AIThinkTank() {}

        @Override
        protected Move doInBackground() throws Exception {

            final MoveStrategy miniMax = new MiniMax(4);
            final Move bestMove = miniMax.execute(Table.get().getGameBoard());
            return bestMove;
        }

        @Override
        public void done() {
            try {
                final Move bestMove = get();
                Table.get().updateComputerMove(bestMove);
                Table.get().updateGameBoard(Table.get().getGameBoard().currentPlayer().makeMove(bestMove).getTransitionBoard());
                Table.get().getMoveLog().addMove(bestMove);
                Table.get().playMoveSound();
                Table.get().getGameHistoryPanel().redo(Table.get().getGameBoard(), Table.get().getMoveLog());
                Table.get().getTakenPiecesPanel().redo(Table.get().getMoveLog());
                Table.get().getBoardPanel().drawBoard(Table.get().getGameBoard());
                Table.get().checkGameOver();

                if (!Table.get().getGameBoard().currentPlayer().isInCheckMate() &&
                        !Table.get().getGameBoard().currentPlayer().isInStaleMate()) {
                    Table.get().moveMadeUpdate(PlayerType.COMPUTER);
                }
            } catch(InterruptedException e) {
                e.printStackTrace();
            } catch(ExecutionException e) {
                e.printStackTrace();;
            }   finally {
                Table.get().aiThinking = false;
            }
        }

    }

    public enum BoardDirection {

        NORMAL {
            @Override
            List<TilePanel> traverse(final List<TilePanel> boardTiles) {
                return boardTiles;
            }

            @Override
            BoardDirection opposite() {
                return FLIPPED;
            }
        },
        FLIPPED {
            @Override
            List<TilePanel> traverse(final List<TilePanel> boardTiles) {
                return Lists.reverse(boardTiles);
            }

            @Override
            BoardDirection opposite() {
                return NORMAL;
            }
        };
        abstract List<TilePanel> traverse(final List<TilePanel> boardTiles);
        abstract BoardDirection opposite();
    }

    private class BoardPanel extends JPanel {
        final List<TilePanel> boardTiles;

        BoardPanel() {
            super(null); // GridLayout hata diya

            this.boardTiles = new ArrayList<>();

            for(int i = 0; i < BoardUtils.NUM_TILES; i++) {
                final TilePanel tilePanel = new TilePanel(this, i);
                this.boardTiles.add(tilePanel);
                add(tilePanel);
            }

            setPreferredSize(new Dimension(500, 500));
            setMinimumSize(new Dimension(250, 250));
            setBackground(Color.BLACK);
        }

        @Override
        public void doLayout() {

            int size = Math.min(getWidth(), getHeight());

            int tileSize = size / 8;

            int boardSize = tileSize * 8;

            int startX = (getWidth() - boardSize) / 2;
            int startY = (getHeight() - boardSize) / 2;

            for(int i = 0; i < getComponentCount(); i++) {

                int row = i / 8;
                int col = i % 8;

                getComponent(i).setBounds(
                        startX + col * tileSize,
                        startY + row * tileSize,
                        tileSize,
                        tileSize
                );
            }
        }

        public void drawBoard(final Board board) {
            removeAll();
            for(final TilePanel tilePanel : boardDirection.traverse(boardTiles)) {
                tilePanel.drawTile(board);
                add(tilePanel);
            }
            validate();
            repaint();
        }
    }

    public static class MoveLog {

        private final List<Move> moves;

        MoveLog() {
            this.moves = new ArrayList<>();
        }

        public List<Move> getMoves() {
            return this.moves;
        }

        public void addMove(final Move move) {
            this.moves.add(move);
        }

        public int size() {
            return this.moves.size();
        }

        public void clear() {
            this.moves.clear();
        }

        public Move removeMove(int index) {
            return this.moves.remove(index);
        }

        public boolean removeMove(final Move move) {
            return this.moves.remove(move);
        }

    }
    
    enum PlayerType {
        HUMAN,
        COMPUTER
    }

    private class TilePanel extends JPanel {

        private final int tileId;
        private BufferedImage pieceImage = null;
        private BufferedImage dotImage = null;
        private boolean isLegalMoveTile = false;
        private boolean isKingInCheck = false;

        TilePanel(final BoardPanel boardPanel, final int tileId) {
            super(new BorderLayout());
            this.tileId = tileId;
            setPreferredSize(TILE_PANEL_DIMENSION);
            assignTileColor();
            assignTilePieceIcon(chessBoard);

            addMouseListener(new MouseListener() {
                @Override
                public void mouseClicked(final MouseEvent e) {
                    // AI ke turn mein board ke saare left clicks ignore karo
                    if (isLeftMouseButton(e) &&
                            gameSetup.isAIPlayer(chessBoard.currentPlayer())) {
                        return;
                    }
                    if (isRightMouseButton(e)) {
                        sourceTile = null;
                        destinationTile = null;
                        humanMovedPiece = null;
                    } else if (isLeftMouseButton(e)) {
                        if (sourceTile == null) {
                            sourceTile = chessBoard.getTile(tileId);
                            humanMovedPiece = sourceTile.getPiece();
                            if (humanMovedPiece == null) {
                                sourceTile = null;
                            }
                        } else {
                            destinationTile = chessBoard.getTile(tileId);
                            final Move move = Move.MoveFactory.createMove(chessBoard, sourceTile.getTileCoordinate(), destinationTile.getTileCoordinate());
                            final MoveTransition transition = chessBoard.currentPlayer().makeMove(move);
                            if(transition.getMoveStatus().isDone()) {
                                chessBoard = transition.getTransitionBoard();
                                moveLog.addMove(move);
                                playMoveSound();
                            }
                            sourceTile = null;
                            destinationTile = null;
                            humanMovedPiece = null;
                        }
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {

                                gameHistoryPanel.redo(chessBoard, moveLog);
                                takenPiecesPanel.redo(moveLog);

                                Table.get().checkGameOver();

                                if(gameSetup.isAIPlayer(chessBoard.currentPlayer()) &&
                                        !chessBoard.currentPlayer().isInCheckMate() &&
                                        !chessBoard.currentPlayer().isInStaleMate()) {

                                    Table.get().moveMadeUpdate(PlayerType.HUMAN);
                                }

                                boardPanel.drawBoard(chessBoard);
                            }
                        });
                    }
                }

                @Override
                public void mousePressed(final MouseEvent e) {}
                @Override
                public void mouseReleased(final MouseEvent e) {}
                @Override
                public void mouseEntered(final MouseEvent e) {}
                @Override
                public void mouseExited(final MouseEvent e) {}
            });

            validate();
        }

        public void drawTile(final Board board) {
            assignTileColor();
            assignTilePieceIcon(board);
            highlightLegals(board);

            isKingInCheck =
                    board.getTile(this.tileId).isTileOccupied() &&
                            board.getTile(this.tileId).getPiece().toString().equals("King") &&
                            board.getTile(this.tileId).getPiece().getPieceAlliance()
                                    == board.currentPlayer().getAlliance() &&
                            board.currentPlayer().isInCheck();

            validate();
            repaint();
        }

        private void assignTilePieceIcon(final Board board) {
            this.pieceImage = null;
            if (board.getTile(this.tileId).isTileOccupied()) {
                try {
                    final String pieceName = board.getTile(this.tileId)
                            .getPiece()
                            .getPieceAlliance()
                            .toString()
                            .substring(0, 1) +
                            board.getTile(this.tileId).getPiece().toString() + ".png";

                    this.pieceImage = ImageIO.read(new File(defaultPieceImagesPath + pieceName));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        private void highlightLegals(final Board board) {
            this.isLegalMoveTile = false;
            if (highlightLegalMoves) {
                for (final Move move : pieceLegalMoves(board)) {
                    if (move.getDestinationCoordinate() == this.tileId) {
                        this.isLegalMoveTile = true;
                        break;
                    }
                }
            }
        }

        private boolean isKingInCheck() {

            if (!chessBoard.currentPlayer().isInCheck()) {
                return false;
            }

            Tile tile = chessBoard.getTile(tileId);

            if (!tile.isTileOccupied()) {
                return false;
            }

            Piece piece = tile.getPiece();

            return piece.getPieceType() == Piece.PieceType.KING &&
                    piece.getPieceAlliance() == chessBoard.currentPlayer().getAlliance();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (isKingInCheck()) {
                g.setColor(new Color(220, 50, 50, 180));
                g.fillRect(0, 0, getWidth(), getHeight());
            }

            Graphics2D g2d = (Graphics2D) g.create();

            // High Quality Anti-Aliasing for Smooth Vectors
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            // 1. LEGAL MOVE HIGHLIGHT (Pehele Background Paint Karenge)
            if (this.isLegalMoveTile) {
                int tileSize = Math.min(getWidth(), getHeight());

                // CAPTURE MOVE: Tile occupied hai toh sirf Tile Background Bright Glow hoga (No Ring!)
                if (this.pieceImage != null) {
                    g2d.setColor(new Color(235, 75, 60, 140)); // Vibrant Red/Orange Transparent Overlay
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                }
                // NORMAL MOVE: Empty tile par standard Bright Green Dot
                else {
                    g2d.setColor(new Color(30, 160, 45, 200));

                    int dotDiameter = (int) (tileSize * 0.35);
                    int x = (getWidth() - dotDiameter) / 2;
                    int y = (getHeight() - dotDiameter) / 2;

                    g2d.fillOval(x, y, dotDiameter, dotDiameter);
                }
            }

            // 2. PIECE IMAGE DRAW (Background Highlight ke Upar Clean Render Hoga)
            if (this.pieceImage != null) {
                int tileSize = Math.min(getWidth(), getHeight());
                int pieceSize = (int) (tileSize * 0.85);
                int x = (getWidth() - pieceSize) / 2;
                int y = (getHeight() - pieceSize) / 2;
                g2d.drawImage(this.pieceImage, x, y, pieceSize, pieceSize, null);
            }

            if (sourceTile != null &&
                    sourceTile.getTileCoordinate() == tileId) {

                g2d.setColor(new Color(255, 215, 0));
                g2d.setStroke(new BasicStroke(4));
                g2d.drawRect(2, 2, getWidth() - 4, getHeight() - 4);
            }

            g2d.dispose();
        }

        private Collection<Move> pieceLegalMoves(final Board board) {

            if (humanMovedPiece == null ||
                    humanMovedPiece.getPieceAlliance() != board.currentPlayer().getAlliance()) {
                return Collections.emptyList();
            }

            List<Move> legalMoves = new ArrayList<>();

            for (Move move : humanMovedPiece.calculateLegalMoves(board)) {

                MoveTransition transition =
                        board.currentPlayer().makeMove(move);

                if (transition.getMoveStatus().isDone()) {
                    legalMoves.add(move);
                }
            }

            return legalMoves;
        }

        private void assignTileColor() {
            if(BoardUtils.EIGHTH_RANK[this.tileId] || BoardUtils.SIXTH_RANK[this.tileId] ||
                    BoardUtils.FOURTH_RANK[this.tileId] || BoardUtils.SECOND_RANK[this.tileId]) {
                setBackground(this.tileId % 2 == 0 ? lightTileColor : darkTileColor);
            } else if(BoardUtils.SEVENTH_RANK[this.tileId] || BoardUtils.FIFTH_RANK[this.tileId] ||
                    BoardUtils.THIRD_RANK[this.tileId] || BoardUtils.FIRST_RANK[this.tileId]) {
                setBackground(this.tileId % 2 != 0 ? lightTileColor : darkTileColor);
            }
        }
    }
}