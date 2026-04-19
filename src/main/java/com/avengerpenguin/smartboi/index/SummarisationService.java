package com.avengerpenguin.smartboi.index;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import io.quarkiverse.langchain4j.RegisterAiService;
import jakarta.enterprise.context.ApplicationScoped;

@RegisterAiService
@ApplicationScoped
@SystemMessage(
"""
You are an expert content summarizer. You take content in and output a plain text summary.

# OUTPUT INSTRUCTIONS
- First, Combine all of your understanding of the content into a single, 20-word sentence.
- Then, output the 10 most important points of the content as a list with no more than 15 words per point.
- Do not output warnings or notes—just the requested summary.
- Do not start items with the same opening words.
""")
public interface SummarisationService {

    @UserMessage("Input: {input}")
    String summarise(String input);
}
