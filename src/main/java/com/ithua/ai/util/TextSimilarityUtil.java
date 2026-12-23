package com.ithua.ai.util;

import com.ithua.ai.constants.BusinessConstants;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * 文本相似度工具：3-gram Jaccard 与 64 位 SimHash 双重比对
 *
 * @author wx
 */
public final class TextSimilarityUtil {

    private static final int NGRAM_SIZE = 3;
    private static final int SIMHASH_BITS = 64;
    private static final double JACCARD_WEIGHT = 0.6;
    private static final double SIMHASH_WEIGHT = 0.4;

    private TextSimilarityUtil() {
    }

    /** 仅保留字母、数字与汉字，统一小写，避免标点与空白影响相似度 */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String lower = text.toLowerCase();
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    /** 生成 n-gram 词片集合 */
    public static Set<String> ngrams(String text) {
        String normalized = normalize(text);
        Set<String> set = new HashSet<>();
        if (normalized.isEmpty()) {
            return set;
        }
        if (normalized.length() <= NGRAM_SIZE) {
            set.add(normalized);
            return set;
        }
        for (int i = 0; i <= normalized.length() - NGRAM_SIZE; i++) {
            set.add(normalized.substring(i, i + NGRAM_SIZE));
        }
        return set;
    }

    /** Jaccard 相似度 = |A ∩ B| / |A ∪ B| */
    public static double jaccard(String textA, String textB) {
        Set<String> a = ngrams(textA);
        Set<String> b = ngrams(textB);
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) intersection.size() / union.size();
    }

    /** FNV-1a 64 位哈希 */
    private static long fnv1a64(String text) {
        long hash = 0xcbf29ce484222325L;
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        for (byte b : bytes) {
            hash ^= (b & 0xffL);
            hash *= 0x100000001b3L;
        }
        return hash;
    }

    /** 计算 SimHash 指纹（64 位） */
    public static long simhash(String text) {
        Set<String> grams = ngrams(text);
        if (grams.isEmpty()) {
            return 0L;
        }
        int[] weights = new int[SIMHASH_BITS];
        for (String gram : grams) {
            long hash = fnv1a64(gram);
            for (int i = 0; i < SIMHASH_BITS; i++) {
                weights[i] += ((hash >>> i) & 1L) == 1L ? 1 : -1;
            }
        }
        long fingerprint = 0L;
        for (int i = 0; i < SIMHASH_BITS; i++) {
            if (weights[i] > 0) {
                fingerprint |= (1L << i);
            }
        }
        return fingerprint;
    }

    /** SimHash 相似度 = 1 - 汉明距离 / 64 */
    public static double simhashSimilarity(String textA, String textB) {
        long a = simhash(textA);
        long b = simhash(textB);
        int distance = Long.bitCount(a ^ b);
        return 1.0 - (double) distance / SIMHASH_BITS;
    }

    /**
     * 综合相似度 = 0.6 × Jaccard + 0.4 × SimHash
     *
     * @return 数组下标：0 综合相似度，1 Jaccard，2 SimHash，均保留 4 位小数
     */
    public static double[] combined(String textA, String textB) {
        double jaccard = jaccard(textA, textB);
        double simhash = simhashSimilarity(textA, textB);
        double combined = JACCARD_WEIGHT * jaccard + SIMHASH_WEIGHT * simhash;
        return new double[]{round4(combined), round4(jaccard), round4(simhash)};
    }

    /** 查重结论：>=0.85 高度疑似重复，>=0.70 需人工复核，其余未发现重复 */
    public static String verdict(double similarity) {
        if (similarity >= BusinessConstants.DUP_HIGH) {
            return BusinessConstants.DUP_HIGH_TEXT;
        }
        if (similarity >= BusinessConstants.DUP_MID) {
            return BusinessConstants.DUP_MID_TEXT;
        }
        return BusinessConstants.DUP_NONE_TEXT;
    }

    public static double round4(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    public static BigDecimal round4BigDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP);
    }
}
