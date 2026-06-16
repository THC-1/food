package com.eatnow.backend.llmrecommendation.intent;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RecommendationIntentParser implements RecommendationIntentAnalyzer {

    private static final Pattern ARABIC_MAX_PRICE = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:元|块|块钱)?\\s*(?:以内|以下|之内|内)");
    private static final Pattern CHINESE_MAX_PRICE = Pattern.compile("(?:不要|别|不能|不想)?\\s*(?:超过|超|高于|大于)\\s*([零一二两三四五六七八九十百\\d]+)");
    private static final Pattern CHINESE_BOUND_PRICE = Pattern.compile("([零一二两三四五六七八九十百\\d]+)\\s*(?:元|块|块钱)?\\s*(?:以内|以下|之内|内)");
    private static final Pattern DIETARY_EXCLUSION = Pattern.compile("(?:不要|不吃|忌|别放|不加|去掉)([^，,。；;\\s]+)");
    private static final List<String> TASTE_HINTS = List.of(
            "清淡", "热乎", "热汤", "有汤", "汤", "酸甜", "开胃", "高蛋白", "补蛋白", "辣"
    );

    @Override
    public RecommendationIntent parse(String message) {
        String normalized = normalize(message);
        Set<String> dietaryExclusions = parseDietaryExclusions(normalized);
        Set<String> tasteHints = parseTasteHints(normalized);
        RecommendationIntent.SpiceConstraint spiceConstraint = parseSpiceConstraint(normalized);

        return RecommendationIntent.builder()
                .maxPrice(parseMaxPrice(normalized))
                .dietaryExclusions(dietaryExclusions)
                .tasteHints(tasteHints)
                .spiceConstraint(spiceConstraint)
                .semanticQueryText(buildSemanticQueryText(normalized))
                .build();
    }

    private BigDecimal parseMaxPrice(String message) {
        if (!StringUtils.hasText(message)) {
            return null;
        }
        if (message.contains("十几块") || message.contains("十几元") || message.contains("十几块钱")) {
            return BigDecimal.valueOf(19);
        }
        BigDecimal arabic = firstArabicPrice(ARABIC_MAX_PRICE, message);
        if (arabic != null) {
            return arabic;
        }
        BigDecimal chinese = firstChinesePrice(CHINESE_MAX_PRICE, message);
        if (chinese != null) {
            return chinese;
        }
        return firstChinesePrice(CHINESE_BOUND_PRICE, message);
    }

    private BigDecimal firstArabicPrice(Pattern pattern, String message) {
        Matcher matcher = pattern.matcher(message);
        if (!matcher.find()) {
            return null;
        }
        return new BigDecimal(matcher.group(1));
    }

    private BigDecimal firstChinesePrice(Pattern pattern, String message) {
        Matcher matcher = pattern.matcher(message);
        if (!matcher.find()) {
            return null;
        }
        Integer value = parseChineseNumber(matcher.group(1));
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private Set<String> parseDietaryExclusions(String message) {
        Set<String> exclusions = new LinkedHashSet<>();
        Matcher matcher = DIETARY_EXCLUSION.matcher(message);
        while (matcher.find()) {
            String value = cleanExclusion(matcher.group(1));
            if (!StringUtils.hasText(value) || isNonDietaryNegativePhrase(value)) {
                continue;
            }
            exclusions.add(value);
        }
        return exclusions;
    }

    private String cleanExclusion(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replaceFirst("^(太|很)", "")
                .replaceFirst("(一点|一些|的|了)$", "")
                .trim();
    }

    private boolean isNonDietaryNegativePhrase(String value) {
        return value.startsWith("超过")
                || value.startsWith("超")
                || value.contains("太辣")
                || value.contains("太油")
                || value.contains("太咸");
    }

    private Set<String> parseTasteHints(String message) {
        Set<String> hints = new LinkedHashSet<>();
        for (String hint : TASTE_HINTS) {
            if (!message.contains(hint)) {
                continue;
            }
            if ("辣".equals(hint) && isNegativeSpicePhrase(message)) {
                continue;
            }
            hints.add(hint);
        }
        return hints;
    }

    private RecommendationIntent.SpiceConstraint parseSpiceConstraint(String message) {
        if (message.contains("不吃辣")
                || message.contains("不要辣")
                || message.contains("不能吃辣")
                || message.contains("不辣")) {
            return RecommendationIntent.SpiceConstraint.NO_SPICY;
        }
        if (message.contains("别太辣") || message.contains("不要太辣") || message.contains("不太辣") || message.contains("少辣")) {
            return RecommendationIntent.SpiceConstraint.NOT_TOO_SPICY;
        }
        return null;
    }

    private boolean isNegativeSpicePhrase(String message) {
        return message.contains("不吃辣")
                || message.contains("不要辣")
                || message.contains("不能吃辣")
                || message.contains("不辣")
                || message.contains("别太辣")
                || message.contains("不要太辣")
                || message.contains("少辣");
    }

    private String buildSemanticQueryText(String message) {
        if (!StringUtils.hasText(message)) {
            return "";
        }
        StringBuilder builder = new StringBuilder(message.trim());
        if (message.contains("胃不舒服")) {
            builder.append(" 清淡 易消化");
        }
        if (message.contains("没胃口")) {
            builder.append(" 开胃");
        }
        return builder.toString().replaceAll("\\s+", " ").trim();
    }

    private String normalize(String message) {
        return message == null ? "" : message.trim();
    }

    private Integer parseChineseNumber(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        if (raw.chars().allMatch(Character::isDigit)) {
            return Integer.parseInt(raw);
        }
        if ("十".equals(raw)) {
            return 10;
        }
        int total = 0;
        int tenIndex = raw.indexOf('十');
        if (tenIndex >= 0) {
            String tens = raw.substring(0, tenIndex);
            String ones = raw.substring(tenIndex + 1);
            total += StringUtils.hasText(tens) ? digitValue(tens.charAt(0)) * 10 : 10;
            if (StringUtils.hasText(ones)) {
                total += digitValue(ones.charAt(0));
            }
            return total;
        }
        int value = 0;
        for (char ch : raw.toCharArray()) {
            value = value * 10 + digitValue(ch);
        }
        return value == 0 ? null : value;
    }

    private int digitValue(char ch) {
        return switch (ch) {
            case '零' -> 0;
            case '一' -> 1;
            case '二', '两' -> 2;
            case '三' -> 3;
            case '四' -> 4;
            case '五' -> 5;
            case '六' -> 6;
            case '七' -> 7;
            case '八' -> 8;
            case '九' -> 9;
            default -> 0;
        };
    }
}
