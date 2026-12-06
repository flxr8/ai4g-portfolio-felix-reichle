# Learning Goal 1

**Title:**
How frontier LLMs differ and why it matters for performance

---

## 1. What will you achieve?

By the end of Week 16 I can explain how frontier LLMs such as Claude, GPT and Gemini work, how they differ from each other, and why that makes them better at certain tasks. Someone else can check this with three deliverables:

1. **Comparison table** of 3–4 frontier models, built from public sources (videos, model and system cards, technical reports, lab blog posts). It covers training approach (pretraining, fine-tuning, RLHF or Constitutional AI), reasoning modes, context length, multimodality, tool use, and what the labs do not disclose.
2. **Small hands-on comparison:** about 20 prompts from task types where the models are said to differ (e.g. coding, long documents, multi-step reasoning), run in the free versions of the models' chat apps and scored with a simple rubric.
3. **Written analysis** that links the differences I observed to the design choices in the table, says where the evidence is weak, and uses public leaderboards (e.g. LMArena) as a reference.

**I will be finished when:**
The comparison table, the hands-on comparison and the written analysis are all in my portfolio by the end of Week 16.

---

## 2. Why do you want to achieve it?

I use LLMs every day for coding, but I treat them as black boxes and pick models based on hype or leaderboards. I want to be able to choose a model for a task and justify the choice from how it was built and trained. That skill will matter in any AI-related job.

---

## 3. How will you achieve it?

Learning activity: video lectures and self-study.

1. Watch Andrej Karpathy's *Deep Dive into LLMs like ChatGPT* (about 3.5 hours) and his follow-up *How I use LLMs*, plus further explainer videos on frontier models, taking notes per concept (pretraining, fine-tuning, RLHF, reasoning, tool use).
2. Read the model cards, system cards and technical reports of Claude, GPT and Gemini, and fill in the comparison table.
3. Design about 20 test prompts and a simple scoring rubric.
4. Run the prompts in the free chat apps with the same wording for each model, and score the answers.
5. Compare my results with public leaderboards such as LMArena, and write the analysis.

---

## 4. Who or what do you need?

**People:**
-

**Tools & software:**
The free versions of ChatGPT, Claude and Gemini; LMArena. No paid services.

**Data & resources:**
YouTube lectures (Karpathy and others); the labs' model cards, system cards and technical reports.

**Possible obstacles, and what I will do about them:**
- The labs do not disclose everything about their models: record what is not disclosed in the table and say where the evidence is weak in the analysis.

---

## 5. Timeline

**Start date:** Week 12 (23 Nov 2026)

**Target completion date:** End of Week 16 (10 Jan 2027)

| Milestone | What is done by then | Deadline |
|---|---|---|
| 1 | Video lectures watched, model cards read | Weeks 12–13 |
| 2 | Comparison table finished | End of Week 13 (6 Dec 2026) |
| 3 | Test prompts designed and run in free chat apps | Weeks 14–15 (20 Dec 2026) |
| 4 | Analysis written, goal complete | End of Week 16 (10 Jan 2027) |

### Gantt chart

```mermaid
gantt
    title Learning Goal 1 - How frontier LLMs differ
    dateFormat YYYY-MM-DD
    axisFormat %b %d

    section Learn
    Videos + comparison table       :a1, 2026-11-23, 14d
    Comparison table finished       :milestone, m1, 2026-12-06, 0d

    section Compare
    Test prompts in free chat apps  :b1, 2026-12-07, 14d

    section Break
    Christmas break                 :done, br, 2026-12-21, 14d

    section Finish
    Analysis + write-up             :c1, 2027-01-04, 7d
    Goal complete                   :milestone, m2, 2027-01-10, 0d
```

---

## 6. Progress log

_Update this as you go through Term 2. Short entries are fine - but date them._

| Date | What I did | Where I am now |
|------|------------|----------------|
| 5. Dec. | Watch "Deep Dive into LLMs like ChatGPT" by Andrej Karpathy | Refreshed memory of which training methods are used in LLMs, better understanding of the reasoning behind them |
| 6. Dec. | Research chatbots to compare in my analysis, create hypotheses for my tests | Deepened understanding of differences between pure models and wrapped chatbots |
