package org.universe912.demo.ui;

import org.universe912.demo.board.Board;
import org.universe912.demo.board.Displacement;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Side;

final class MoveNotation {
    private MoveNotation() {}

    static String format(Board board, Displacement move) {
        Position from = move.start();
        Position to = move.target();

        Piece piece = board.pieceAt(from).orElseThrow();
        Side pieceSide = piece.pieceSide();
        PieceType pieceType = piece.pieceType();

        boolean red = (pieceSide == Side.RED);

        // 红方为汉字，黑方为数字
        String chars = red
                        ? "一二三四五六七八九"
                        : "123456789";
        
        String name = PieceView.nameOf(piece);
        String actionString = "";

        // 判断是否在同一路上
        boolean sameY = false;
        boolean ahead = false;
        for (int row = 0; row < 10; row++) {
            if (row != from.x() && piece.equals(board.pieceAt(row, from.y()).orElse(null))) {
                sameY = true;
                // 从黑方开始计x
                ahead = red ? (row > from.x()) : (row < from.x());
                break;
            }
        }

        // 使用前/后+名字
        if (sameY) {
            actionString += (ahead ? "前" : "后") + name;
        } else {
            actionString += name + (chars.charAt(red ? (8-from.y()) : from.y()));
        }

        // 退 / 平 / 进
        switch (pieceType) {
            case CHARIOT, CANNON, SOLDIER, GENERAL -> {
                int deltaX = from.x() - to.x();

                // 平
                if (deltaX == 0) {
                    actionString += "平" + chars.charAt(red ? 8 - to.y() : to.y());
                } else {
                    if (red) {
                        actionString += ((deltaX > 0) ? "进" : "退") + chars.charAt(Math.abs(deltaX) - 1)   ;
                    } else {
                        actionString += ((deltaX < 0) ? "进" : "退") + chars.charAt(Math.abs(deltaX) - 1);
                    }
                }
            }
            case null, default -> {
                int deltaX = from.x() - to.x();
                if (red) {
                        actionString += ((deltaX > 0) ? "进" : "退") + chars.charAt(red ? 8 - to.y() : to.y());
                    } else {
                        actionString += ((deltaX < 0) ? "进" : "退") + chars.charAt(red ? 8 - to.y() : to.y());
                }
            }
        }
        return actionString;
    }
}
