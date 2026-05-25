package com.eatnow.backend.llmrecommendation.intent;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class ConversationIntentMerger {

    private static final List<String> CONTINUATION_TERMS = List.of(
            "\u5bf9", "\u662f", "\u6ca1\u9519", "\u5c31\u662f", "\u53ef\u4ee5", "\u597d", "\u55ef", "\u5c31\u8fd9\u4e2a",
            "\u63a8\u8350", "\u63a8\u8350\u4e00\u4e0b", "\u63a8\u8350\u4e00\u4e0b\u5427", "\u6765\u4e00\u4e2a", "\u9009\u4e00\u4e2a"
    );
    private static final Pattern HAS_TERM = Pattern.compile(".*(?:\u6709\u6ca1\u6709|\u6709)([^，。！？?\\s]+?)(?:\u5417|\u561b|\u4e48)?[？?]?$");
    private static final Pattern WANT_TERM = Pattern.compile(".*(?:\u60f3\u5403|\u8981\u5403|\u6765\u70b9|\u6765\u4efd)([^，。！？?\\s]+).*");
    private static final Pattern CLEAR_TERM = Pattern.compile(".*(?:\u4e0d\u8981|\u4e0d\u60f3\u5403)([^，。！？?\\s]+?)\u4e86.*");

    public EffectiveRecommendationIntent merge(
            String message,
            RecommendationIntent parsedIntent,
            ConversationIntentState currentState,
            boolean currentRecommendationRequested
    ) {
        RecommendationIntent safeParsed = parsedIntent == null ? new RecommendationIntent() : parsedIntent;
        ConversationIntentState state = copyState(currentState);
        String normalizedMessage = normalize(message);
        LinkedHashSet<String> terms = new LinkedHashSet<>(safeSet(state.getExplicitFoodTerms()));
        String clearedTerm = clearedTerm(normalizedMessage);
        removeClearedTerm(clearedTerm, terms);
        terms.addAll(extractFoodTerms(normalizedMessage));

        boolean hasState = hasConversationState(state);
        boolean continuation = isContinuation(normalizedMessage);
        boolean confirmedPending = false;
        boolean recommendationRequested = currentRecommendationRequested;

        if (continuation && hasState) {
            recommendationRequested = true;
            ConversationIntentState.PendingConfirmation pending = state.getPendingConfirmation();
            if (pending != null) {
                addIfText(terms, pending.getSourceQuery());
                addIfText(terms, pending.getText());
                state.setPendingConfirmation(null);
                confirmedPending = true;
            }
        }

        RecommendationIntent effective = safeParsed.toBuilder()
                .dietaryExclusions(new LinkedHashSet<>(safeSet(safeParsed.getDietaryExclusions())))
                .tasteHints(mergedTasteHints(safeParsed, state))
                .semanticQueryText(resolveSemanticQuery(safeParsed, state, terms, continuation && hasState, clearedTerm))
                .build();

        state.setExplicitFoodTerms(terms);
        state.setTasteHints(new LinkedHashSet<>(effective.getTasteHints()));
        state.setSemanticQueryText(effective.getSemanticQueryText());
        state.setUpdatedAt(LocalDateTime.now());

        return new EffectiveRecommendationIntent(effective, state, recommendationRequested, terms, confirmedPending);
    }

    private ConversationIntentState copyState(ConversationIntentState original) {
        ConversationIntentState copy = new ConversationIntentState();
        if (original == null) {
            return copy;
        }
        copy.setSemanticQueryText(original.getSemanticQueryText());
        copy.setExplicitFoodTerms(new LinkedHashSet<>(safeSet(original.getExplicitFoodTerms())));
        copy.setTasteHints(new LinkedHashSet<>(safeSet(original.getTasteHints())));
        copy.setPendingConfirmation(original.getPendingConfirmation());
        copy.setUpdatedAt(original.getUpdatedAt());
        return copy;
    }

    private boolean hasConversationState(ConversationIntentState state) {
        return state.getPendingConfirmation() != null
                || !safeSet(state.getExplicitFoodTerms()).isEmpty()
                || StringUtils.hasText(state.getSemanticQueryText());
    }

    private boolean isContinuation(String message) {
        return CONTINUATION_TERMS.stream().anyMatch(term -> message.equals(term) || message.contains(term));
    }

    private LinkedHashSet<String> extractFoodTerms(String message) {
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        addMatch(terms, HAS_TERM.matcher(message));
        addMatch(terms, WANT_TERM.matcher(message));
        return terms;
    }

    private void addMatch(Set<String> terms, Matcher matcher) {
        if (matcher.matches()) {
            addIfText(terms, cleanTerm(matcher.group(1)));
        }
    }

    private String clearedTerm(String message) {
        Matcher matcher = CLEAR_TERM.matcher(message);
        if (!matcher.matches()) {
            return "";
        }
        return cleanTerm(matcher.group(1));
    }

    private void removeClearedTerm(String clearedTerm, Set<String> terms) {
        if (!StringUtils.hasText(clearedTerm)) {
            return;
        }
        terms.removeIf(term -> term.equals(clearedTerm) || term.contains(clearedTerm) || clearedTerm.contains(term));
    }

    private String resolveSemanticQuery(
            RecommendationIntent parsed,
            ConversationIntentState state,
            Set<String> terms,
            boolean inheritState,
            String clearedTerm
    ) {
        if (inheritState && StringUtils.hasText(state.getSemanticQueryText())) {
            return appendMissingTerms(removeClearedTermText(state.getSemanticQueryText(), clearedTerm), terms);
        }
        String parsedText = removeClearedTermText(parsed.getSemanticQueryText(), clearedTerm);
        if (StringUtils.hasText(parsedText) && (!isContinuation(normalize(parsedText)) || !inheritState)) {
            return appendMissingTerms(parsedText.trim(), terms);
        }
        if (StringUtils.hasText(state.getSemanticQueryText())) {
            return appendMissingTerms(removeClearedTermText(state.getSemanticQueryText(), clearedTerm), terms);
        }
        return terms.stream().collect(Collectors.joining(" "));
    }

    private LinkedHashSet<String> mergedTasteHints(RecommendationIntent parsed, ConversationIntentState state) {
        LinkedHashSet<String> hints = new LinkedHashSet<>(safeSet(state.getTasteHints()));
        hints.addAll(safeSet(parsed.getTasteHints()));
        return hints;
    }

    private String appendMissingTerms(String text, Set<String> terms) {
        StringBuilder builder = new StringBuilder(text == null ? "" : text.trim());
        for (String term : terms) {
            if (StringUtils.hasText(term) && !builder.toString().contains(term)) {
                if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(term);
            }
        }
        return builder.toString().trim();
    }

    private void addIfText(Set<String> terms, String value) {
        String cleaned = cleanTerm(value);
        if (StringUtils.hasText(cleaned)) {
            terms.add(cleaned);
        }
    }

    private String cleanTerm(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("^(\\u5417|\\u561b|\\u4e48|\\u7684)", "")
                .replaceAll("(\\u5417|\\u561b|\\u4e48|\\u5427|\\u5462|\\u5440|\\u554a|\\u7684)$", "")
                .trim();
    }

    private String removeClearedTermText(String text, String clearedTerm) {
        if (!StringUtils.hasText(text) || !StringUtils.hasText(clearedTerm)) {
            return text;
        }
        return text.replace(clearedTerm, "")
                .replace("\u4e0d\u8981\u4e86", "")
                .replace("\u4e0d\u60f3\u5403\u4e86", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Set<String> safeSet(Set<String> source) {
        return source == null ? Set.of() : source;
    }

    private String normalize(String message) {
        return message == null ? "" : message.trim();
    }
}
