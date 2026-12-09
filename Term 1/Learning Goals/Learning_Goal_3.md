# Learning Goal 3

**Title:**
Offline speech recognition and free-speech commands on Android

---

## 1. What will you achieve?

By the end of Week 17 I have a small Android demo app in Kotlin that I can show in my thesis interview. It recognises spoken German completely offline and turns a freely spoken sentence into an app action. Someone else can check this with three deliverables:

1. **Single-screen app:** press a button, speak, and see the transcript, produced on the phone by an offline speech engine such as Vosk or Whisper, even in flight mode.
2. **Free-speech feature:** a local language model (e.g. Gemma via Google's LiteRT-LM) maps sentences like "Zeig mir das nächste Teil" to one of about five predefined actions and shows which action it chose.
3. **Write-up and demo video:** what works, how fast it responds, where it fails (e.g. noise or accents), and what would need to change for a real product.

**I will be finished when:**
The demo app works offline on my phone and the write-up and demo video are in my portfolio by the end of Week 17.

---

## 2. Why do you want to achieve it?

This goal prepares me for my bachelor thesis interview. The thesis involves replacing cloud-based Google speech recognition in an Android app for RealWear smart glasses with a local, data-secure solution, and enabling free speech instead of fixed commands. A working demo shows that I already understand the problem. It also combines my Mobile Media background with AI, and keeping voice data on the device protects users' privacy.

---

## 3. How will you achieve it?

Learning activity: project-based learning with official guides and open-source examples.

1. Complete DeepLearning.AI's free short course *Introduction to On-Device AI* (about 1 hour) and run its code examples.
2. Set up a minimal Kotlin app with microphone input.
3. Add offline German speech recognition, starting from the speech engine's Android example.
4. Add the local language model and limit it to a handful of actions, following the official LiteRT-LM Android guide and the source code of Google's AI Edge Gallery app.
5. Try it with about 20 test sentences, note what goes wrong, and record a demo video.

---

## 4. Who or what do you need?

**People:**
My supervisor, for feedback.

**Tools & software:**
Android Studio, Kotlin and my own Android phone; an open-source speech engine (e.g. Vosk or whisper.cpp); LiteRT-LM.

**Data & resources:**
A small open model from Hugging Face; the DeepLearning.AI short course; the official LiteRT-LM documentation and AI Edge Gallery source code; the speech engines' example apps.

**Possible obstacles, and what I will do about them:**
- Recognition may fail with noise or accents: test with about 20 sentences and document the failures in the write-up.

---

## 5. Timeline

**Start date:** Week 13 (30 Nov 2026)

**Target completion date:** End of Week 17 (17 Jan 2027)

| Milestone | What is done by then | Deadline |
|---|---|---|
| 1 | Short course completed, app set up | Weeks 13–14 (13 Dec 2026) |
| 2 | Offline speech recognition working | End of Week 15 (20 Dec 2026) |
| 3 | Free speech with a local language model | Week 16 (10 Jan 2027) |
| 4 | Tested, write-up and demo video done, goal complete | End of Week 17 (17 Jan 2027) |

### Gantt chart

```mermaid
gantt
    title Learning Goal 3 - Offline speech AI on Android
    dateFormat YYYY-MM-DD
    axisFormat %b %d

    section Setup
    Course + app setup          :a1, 2026-11-30, 14d

    section Build
    Offline speech recognition  :b1, 2026-12-14, 7d

    section Break
    Christmas break             :done, br, 2026-12-21, 14d

    section Build (cont.)
    Free speech with local LLM  :b2, 2027-01-04, 7d

    section Finish
    Test, write-up, demo video  :c1, 2027-01-11, 7d
    Goal complete               :milestone, m1, 2027-01-17, 0d
```

---

## 6. Progress log

_Update this as you go through Term 2. Short entries are fine - but date them._

| Date | What I did | Where I am now |
|---|---|---|
| 9. Dec. | App setup | refreshed knowledge of kotlin basics |
