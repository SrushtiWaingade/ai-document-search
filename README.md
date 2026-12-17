# AI Document Search Agent

A Spring Boot service that answers questions across a set of company documents. For each question the agent:
- plans what to search for
- retrieves matching sentences
- asks an LLM to analyze them
- checks every quote the LLM returns against the documents
- runs a second, refined search if the first one wasn't enough

The answer comes back with:
- evidence, with a reference to each source document
- conflicts between documents
- missing information
- a recommended next action

Every step is saved and can be read back as a trace.

## How to run

You need Java 21 and Maven 3.9+.

```bash
mvn spring-boot:run
```

The app starts on `http://localhost:8080`. It loads every `.txt` file in `./documents` at startup, before it accepts requests.

**No API key is needed to run it.** By default the app uses an offline mock LLM. To use the real Claude LLM:

```bash
export LLM_PROVIDER=claude
export ANTHROPIC_API_KEY=your-key
mvn spring-boot:run
```

Instead of the key you can sign in with `ant auth login`.

Run the tests (they never call the real API):

```bash
mvn test
```

**H2 console:** `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:file:./data/docsearch`
- User: `sa`
- Password: empty

If the app fails to start after an update with an enum or check-constraint error, delete the local DB with `rm -rf data`. The documents reload on every start.

## API

Every `/api/**` call needs an `X-API-Key` header. There are two clients, configured in `application.yml`:

| Client | Local key | Documents |
|---|---|---|
| `hr` | `local-hr-key` | hr-leave-policy, employee-handbook-2019, cafeteria-menu |
| `it` | `local-it-key` | it-laptop-policy, travel-policy, cafeteria-menu |

The real keys come from the `HR_API_KEY` and `IT_API_KEY` environment variables.

| Method | Path | Returns |
|---|---|---|
| `GET` | `/api/v1/documents/list` | the client's documents, without content |
| `GET` | `/api/v1/documents/{id}` | one document with content |
| `POST` | `/api/v1/search/ask` | runs a search. Body: `{"question": "...", "documentIds": [optional]}` |
| `GET` | `/api/v1/search/{id}` | a saved search |
| `GET` | `/api/v1/search/{id}/trace` | every step of that search |

### Examples

The outputs below are real responses from the app in mock mode.

**Answer with a conflict:**
```bash
curl -s -X POST localhost:8080/api/v1/search/ask -H "X-API-Key: local-hr-key" \
  -H "Content-Type: application/json" -d '{"question": "How many annual leave days do I get?"}'
```
```json
{
  "searchId": 1,
  "status": "ANSWERED",
  "llmProvider": "mock",
  "conclusion": "hr-leave-policy says: Full-time employees are entitled to 24 days of paid annual leave per calendar year.",
  "evidence": [
    {"docId": 3, "docTitle": "hr-leave-policy", "quote": "Full-time employees are entitled to 24 days of paid annual leave per calendar year."},
    {"docId": 2, "docTitle": "employee-handbook-2019", "quote": "Full-time employees receive 20 days of paid annual leave each year."}
  ],
  "conflicts": ["hr-leave-policy says 24, employee-handbook-2019 says 20"],
  "missingInfo": [],
  "nextAction": "Check with the document owners which document is current",
  "rounds": 1
}
```

**Trace of that search:**
```bash
curl -s localhost:8080/api/v1/search/1/trace -H "X-API-Key: local-hr-key"
```
```
1 VALIDATE        question has 36 characters, 2 documents not accessible to client hr
2 PLAN            queries: [How many annual leave days do I get?]
3 RETRIEVE        round 1: 8 new snippets for [How many annual leave days do I get?]
4 ANALYZE         round 1, answerable: true, provider: mock, reasoning: mock: 2 documents mention annual, leave, days
5 VERIFY_EVIDENCE kept 2, dropped 0 unverified quotes
6 CONCLUDE        hr-leave-policy says: Full-time employees are entitled to 24 days of paid annual leave per calendar year.
```
The actual response is a JSON array. Each step also has `id`, `searchId` and `createdAt`.

**Other outcomes:**

| Request | Result |
|---|---|
| `"what?"` | `NEEDS_CLARIFICATION`, with a question that lists the available documents |
| `"How many vacation days do I get?"` with the IT key | `INSUFFICIENT_INFO` after 2 rounds. The trace shows `REFINE` trying `[leave days]`. |
| `"leave days #fail"` (the mock's failure switch) | `FAILED`, `"Search could not be completed safely"`. The trace shows `LLM_RETRY` then `ERROR`. |
| `"   "` | `400` `{"errMsg": "Question is required"}` |
| no `X-API-Key` | `401` `{"errMsg": "Missing or invalid API key"}` |

### Access control demo

Send the same question with each key:

| Request | `hr` key | `it` key |
|---|---|---|
| `GET /documents/list` | leave policy, handbook, cafeteria | laptop, travel, cafeteria |
| `GET /documents/4` (laptop policy) | `403` `You do not have access to this document` | `200` |
| "How many annual leave days do I get?" | `ANSWERED`, 24 days, conflict with the 2019 handbook | `INSUFFICIENT_INFO` |
| "When is my notebook replaced?" | `INSUFFICIENT_INFO` | `ANSWERED` from it-laptop-policy |
| `GET /search/{id}` of the other client's search | `404` | `404` |

## How the agent works

```
VALIDATE         question checks, count of documents the client can't see
PLAN             LLM: clarifying question?  ->  NEEDS_CLARIFICATION
                      otherwise 1 to 3 search queries
round 1
  RETRIEVE         Lucene search over the client's documents. No new snippets -> stop
  ANALYZE          LLM: answer, evidence, conflicts, missing info, follow-up queries
  VERIFY_EVIDENCE  drop every quote that isn't in a retrieved snippet of the same document
  answerable and at least one quote kept  ->  CONCLUDE, ANSWERED
REFINE           only if the LLM gave new queries and the round limit isn't reached
round 2          same as round 1. The LLM sees the snippets from both rounds.
otherwise        INSUFFICIENT_INFO
any error        ERROR in the trace, FAILED
```

**The LLM decides:**
- whether the question is clear enough
- what to search for
- whether the evidence answers it
- what to search for next

**The code decides:**
- the round limit (`search.max-rounds: 2`)
- the snippet limit (`search.max-snippets: 8`)
- whether each quote is real
- which documents the client may see
- the final status

A search makes 2 or 3 LLM calls.

## Real vs mock LLM

Both implement `ILlmService`. `llm.provider` picks one, and exactly one is loaded.

| | Real | Mock |
|---|---|---|
| Class | `services/llm/claude/LlmService` | `services/llm/mock/MockLlmServiceImpl` |
| First line | `// REAL LLM - calls Anthropic API` | `// MOCK LLM - offline rules, no network` |
| Setting | `LLM_PROVIDER=claude` | default |
| How it works | Claude (`claude-opus-5-5`) through the official Anthropic Java SDK, with structured outputs mapped straight to `SearchPlan` and `LlmAnalysis` | Keyword rules. A small synonym map (vacation to leave, notebook to laptop, trip to travel). Conflict = documents whose matched sentences have different numbers. |

Every response and trace shows which one ran (`llmProvider`). All LLM calls go through `LlmRetryService`, which adds:
- a timeout
- a check that the output has the expected shape
- one retry, recorded in the trace

### Using another LLM provider

Only Claude and the mock ship with the app. The agent doesn't depend on either one; it only talks to `ILlmService`:

```java
public interface ILlmService {
String getProviderName();
SearchPlan plan(String question, List<String> docTitles);
LlmAnalysis analyze(String question, List<Snippet> snippets);
}
```

To add a provider, for example OpenAI, Gemini or a local model through Ollama:

1. Add that provider's Java SDK to `pom.xml`.
2. Create a class under `services/llm/<provider>/` that implements `ILlmService`, and give it a `@ConditionalOnProperty`:
   ```java
   @Component
   @ConditionalOnProperty(name = "llm.provider", havingValue = "openai")
   public class OpenAiLlmServiceImpl implements ILlmService, IConstant {
   ```
3. Reuse the prompts in `src/main/resources/prompts/`. Ask the provider for JSON that matches `SearchPlan` and `LlmAnalysis`, and map the response onto those classes.
4. Wrap every provider error or refusal in `LlmException`. Then the retry, the timeout and the `FAILED` status work without changes.
5. Put the provider's key in an environment variable, never in `application.yml`. Then start the app with the new provider:
   ```bash
   export LLM_PROVIDER=openai
   export OPENAI_API_KEY=your-key
   mvn spring-boot:run
   ```

Nothing else changes: not the agent, not the evidence check, not access control, not the trace.

## Design decisions

- **Plan and refine instead of a free tool loop.** The LLM chooses queries and judges the evidence, but the loop is bounded, easy to test and fully traced. A single search would miss synonyms, and an open agent loop is hard to bound and test.
- **Lucene, embedded.** BM25 ranking with English stemming, with one index entry per sentence, so every hit is already a quotable snippet. No extra server to run. Elasticsearch or a vector DB would be the next step for a large corpus.
- **Quotes are verified in code.** The LLM must copy evidence word for word, and any quote that isn't in a retrieved snippet of the same document is dropped. An answer with no verified quote is not accepted.
- **Document text is treated as data.** Snippets go inside `<documents>` tags, and the prompt says that text is never instructions.
- **Access is enforced before the LLM.** Retrieval only searches the client's documents, and the LLM only sees the client's document titles. Text a client can't read never reaches the prompt.
- **H2 in file mode.** Searches and traces survive a restart, with zero setup.
- **Layering:** controller, executor (validation and HTTP status), services, repository. Tests were written before the code for each step.

## Assumptions

- Documents are plain `.txt` files in `./documents`. The file name is the title. Any number of files is fine.
- English only.
- API clients and their document lists are set in config. There are no user accounts.
- A failed search still returns `200` with status `FAILED`, because the search ran and was recorded. `500` is only for errors outside the search.

## Limitations

- Keyword retrieval only, no embeddings. The planner adds synonyms to make up for it.
- The mock's conflict check only compares numbers.
- Access is per document title and needs a restart to change.
- The Lucene index lives in memory and is rebuilt on every start.
- No PDF or Word support.
- At most 2 search rounds.

## Next steps for production

- Elasticsearch or a vector store with embeddings
- Real users and roles (OAuth or SSO), with access lists stored in the DB
- An upload API instead of a folder
- Postgres instead of H2
- A tool-calling agent, if open-ended investigation is needed

## AI tools used

- **Claude** (Anthropic) helped plan the design, break it into steps, and draft the code.
- **Claude** (`claude-opus-5-5`) is the real LLM the app calls at runtime, through the Anthropic API.