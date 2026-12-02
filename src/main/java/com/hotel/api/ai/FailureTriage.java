package com.hotel.api.ai;

/**
 * Produces a short diagnosis of a failed API scenario for the Cucumber report from the error and the
 * HTTP transcript (every request and response of the scenario). With Claude online the diagnosis is
 * written by the model; offline it is a plain structured summary of the same facts.
 */
public final class FailureTriage {

    private FailureTriage() {
    }

    public static String diagnose(String scenarioName, String error, String transcript) {
        AiAssistant ai = AiAssistant.get();
        String clipped = transcript.length() > 8000 ? transcript.substring(transcript.length() - 8000) : transcript;
        if (ai.isOnline()) {
            String system = """
                    You are a senior API test automation engineer triaging a failed REST Assured Cucumber scenario.
                    Reply in Markdown with exactly these headings: Summary, Likely cause, Evidence, Suggested fix.
                    Be concrete and brief (under 150 words). Say whether this looks like an API defect, a contract change,
                    a test/assertion problem, test data, or an environment/timing issue.""";
            String user = "Scenario: " + scenarioName + "\nError: " + error + "\nHTTP transcript (latest last):\n" + clipped;
            String reply = ai.ask(system, user, 1024).orElse(null);
            if (reply != null) {
                return "### AI failure triage (Claude)\n" + reply;
            }
        }
        String lastLine = clipped.lines().filter(l -> l.startsWith("< ")).reduce((a, b) -> b).orElse("(no response recorded)");
        return "### Failure triage (offline summary)\n"
                + "- Scenario: " + scenarioName + "\n"
                + "- Error: " + (error == null ? "" : error.lines().findFirst().orElse("")) + "\n"
                + "- Last response: " + lastLine + "\n"
                + "- Requests in scenario: " + clipped.lines().filter(l -> l.startsWith("> ")).count() + "\n"
                + "- Set ANTHROPIC_API_KEY to get a model-written diagnosis here.";
    }
}
