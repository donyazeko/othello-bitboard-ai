package de.lmu.bio.ifi;

final class TranspositionTable {

    enum BoundType {
        EXACT, LOWER_BOUND, UPPER_BOUND
    }

    record Entry(
            long myPieces,
            long opponentPieces,
            int depth,
            int score,
            BoundType bound,
            int bestMove,
            int searchAge
    ) {}

    ///DISCLAIMER:
    /// The 64-bit mixing constants (Fibonacci / MurmurHash3) were suggested by AI!!!!

    // 64-Bit (floor(2^64 / phi)) fuer Fibonacci-Hashing:
    // verteilt benachbarte Bitboard-Werte gleichmaeessig ueber den gesamten Hash-Raum.
    private static final long GOLDEN_RATIO_HASH = 0x9E3779B97F4A7C15L;

    // Ungerade 64-Bit-Mischkonstante (bekannt aus MurmurHash3):
    private static final long MURMUR_HASH_CONST = 0xC2B2AE3D27D4EB4FL;

    private final Entry[] table;
    private final int indexMask;
    private int currentSearchAge = 0;

    TranspositionTable(int sizeBits) {
        int capacity = 1 << sizeBits;
        this.table = new Entry[capacity];
        this.indexMask = capacity - 1;
    }

    void nextSearch() {
        currentSearchAge++;
    }

    Entry find(long myPieces, long opponentPieces) {
        int index = calculateIndex(myPieces, opponentPieces);
        Entry entry = table[index];

        // no hash collision
        if (entry != null && entry.myPieces == myPieces && entry.opponentPieces == opponentPieces) {
            return entry;
        }
        return null;
    }

    void store(long myPieces, long opponentPieces, int depth, int score, BoundType bound, int bestMove) {
        int index = calculateIndex(myPieces, opponentPieces);
        Entry existing = table[index];


        boolean isFromCurrentSearch = (existing != null && existing.searchAge == currentSearchAge);
        if (isFromCurrentSearch && existing.depth > depth) {
            return;
        }

        table[index] = new Entry(myPieces, opponentPieces, depth, score, bound, bestMove, currentSearchAge);
    }

    private int calculateIndex(long myPieces, long opponentPieces) {

        long rotatedOpponent = Long.rotateLeft(opponentPieces, 32); //32: half board bits
        long hash = (myPieces * GOLDEN_RATIO_HASH) ^ (rotatedOpponent * MURMUR_HASH_CONST);

        hash ^= (hash >>> 29); //29: hash mix shift

        return (int) hash & indexMask;
    }
}