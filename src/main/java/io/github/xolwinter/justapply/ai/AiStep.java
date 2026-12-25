package io.github.xolwinter.justapply.ai;

/**
 * One task given to an AI. Building the prompt and using the answer are separate, so the person can also carry the
 * prompt to their own chat and paste the answer back.
 */
public interface AiStep {

    /** Used in the URL: /api/ai/{name}/{id} */
    String name();

    String prompt(long id);

    /** Checks and stores the answer, then returns the updated object to show. */
    Object apply(long id, String answer);
}
