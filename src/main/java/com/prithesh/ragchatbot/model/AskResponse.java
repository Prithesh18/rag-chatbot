package com.prithesh.ragchatbot.model;

import java.util.List;

public record AskResponse(String answer, List<SourceChunk> sources) {
}
