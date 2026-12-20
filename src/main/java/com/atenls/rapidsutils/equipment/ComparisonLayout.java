package com.atenls.rapidsutils.equipment;

/** All coordinates are in GUI pixels. Only a single oversized primary tooltip needs scaling. */
public record ComparisonLayout(int x, int y, float scale, int primaryX, int comparisonX,
                               int primaryView, int comparisonView, int comparisonY) {
    public static final int GAP = 12;
    private static final int MARGIN = 12;
    private static final int STACK_GAP = 20;

    public static int availableWidth(int screenWidth) {
        return Math.max(1, screenWidth - 2 * MARGIN);
    }

    public static ComparisonLayout place(int screenWidth, int screenHeight, int preferredX, int preferredY,
                                         int primaryWidth, int primaryHeight, int comparisonWidth, int comparisonHeight) {
        int width = availableWidth(screenWidth);
        int height = Math.max(1, screenHeight - 2 * MARGIN);
        float scale = primaryWidth > width ? (float) width / primaryWidth : 1F;
        int primaryPixels = (int) Math.ceil(primaryHeight * (double) scale);
        int totalWidth = primaryWidth + GAP + comparisonWidth;
        if (totalWidth > width) {
            int space = Math.max(2, height - STACK_GAP);
            // Split the viewport evenly, then give unused space to the longer panel.
            int first = Math.min(primaryPixels, Math.max(space / 2, space - comparisonHeight));
            int second = Math.min(comparisonHeight, space - first);
            int x = anchor(preferredX, width, Math.max(primaryWidth, comparisonWidth));
            int y = anchor(preferredY, height, first + STACK_GAP + second);
            int primaryView = Math.min(primaryHeight, Math.max(1, (int) (first / scale)));
            return new ComparisonLayout(x, y, scale, 0, 0, primaryView, second, first + STACK_GAP);
        }
        boolean onRight = preferredX + totalWidth <= screenWidth - MARGIN
                || preferredX - (comparisonWidth + GAP) < MARGIN;
        int primaryX = onRight ? 0 : comparisonWidth + GAP;
        int comparisonX = onRight ? primaryWidth + GAP : 0;
        int x = anchor(preferredX - primaryX, width, totalWidth);
        int y = anchor(preferredY, height, Math.max(primaryHeight, comparisonHeight));
        return new ComparisonLayout(x, y, 1F, primaryX, comparisonX,
                Math.min(primaryHeight, height), Math.min(comparisonHeight, height), 0);
    }

    private static int anchor(int preferred, int available, int size) {
        return Math.max(MARGIN, Math.min(preferred, MARGIN + available - size));
    }
}
