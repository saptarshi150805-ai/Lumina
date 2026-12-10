# Lumina's next-song model

An online ranking model that runs inside the app. No network, no server. It re-ranks the song pool every time the user finishes or skips a song, and it takes about 1.6 ms to rank 430 songs.

## What it does

For each candidate song it computes 19 numbers (features) and scores them with a weight vector:

bias, how often the song follows the current one, how often it follows the last two, genre affinity, artist affinity, genre at this hour, in the user's profile, liked, played in the last 5, same genre as current, genre on weekdays or weekends, skip rate, never played, same artist as current, familiarity, this song at this hour, evidence behind each transition count, and (when nothing is playing) what the user usually starts the session with.

The scores go through a softmax, which gives the percentage on screen ("22% likely next"). After each play the weights take one gradient step: a song finished past 60% counts as a positive and is contrasted with two random negatives; a skip before 30% pushes its score down. Counts decay a little with each play, so habits can change. The weights start from a prior that was fitted offline on simulated listeners. The whole saved model is 177 bytes. Listening history (last 800 plays) stays on the device and is replayed to refit the model if the version changes.

Every prediction has a reason line ("Fits a sequence you repeat", "You play X a lot"), built from the features that raised its score most.

## Benchmark

Method: prequential. The model predicts each play, is scored, then learns from it, in time order, like real use. The listeners are **simulated by a generator I wrote**: four types (habit, mood, explorer, weekend) with invented behavior. It never saw real people. Seeds for tuning (dev), fitting the prior (fit) and scoring (test) are separate. The test seeds were scored twice: once with an 18-feature version and once with the shipped 19-feature version.

Held-out test, hit@k = the real next song was in the top k:

| Small catalogue, 48 listeners, 60 days | hit@1 | hit@3 | hit@5 | MRR |
|---|---|---|---|---|
| random | 3.5 | 10.3 | 17.2 | 13.6 |
| most popular | 18.1 | 36.8 | 50.0 | 33.6 |
| "what followed last time" (Markov) | 20.8 | 38.8 | 50.8 | 35.6 |
| earlier Lumina model (v1) | 18.7 | 37.8 | 49.8 | 33.8 |
| **shipped model (v2)** | **22.7** | **42.2** | **54.3** | **37.9** |

| Large catalogue, 120 songs, 24 listeners, 40 days | hit@1 | hit@3 | hit@5 | MRR |
|---|---|---|---|---|
| random | 0.8 | 2.4 | 4.1 | 4.4 |
| most popular | 6.7 | 16.7 | 23.5 | 16.3 |
| Markov | 12.5 | 20.7 | 26.5 | 20.8 |
| v1 | 9.1 | 16.5 | 22.1 | 17.0 |
| **v2** | **13.1** | **22.2** | **28.8** | **21.9** |

Differences with 95% confidence intervals (v2 minus the other, hit@1):

- vs v1: +4.0 points (small, CI 3.1 to 4.9), +4.0 (large, CI 2.4 to 5.6)
- vs Markov: +1.8 points (small, CI 1.3 to 2.4), +0.6 (large, CI 0.0 to 1.2)

Read this fairly: v2 clearly beats the old model and "most popular". Over the plain "what followed last time" rule it is a modest gain, and in the large catalogue that gain is borderline. For "explorer" listeners, who rarely repeat, every model is weak.

## What the numbers do not say

- They come from **simulated listeners**. Real taste is messier, so real accuracy can be higher or lower. Treat them as a regression test, not a promise.
- A brand-new user starts from the prior and learns over the first 50 to 200 plays. The benchmark shows it is weakest in that range.
- The demo history shipped in the app is invented.

## Real accuracy on the phone

The app records, on the device, how often your own picks were in the model's top 3, and how often songs the model chose were listened through rather than skipped. See Home > Your listening > Details > "Prediction check". That is the number to trust once there is real use.

## Files

`MODEL:BEGIN` to `MODEL:END` in `app/src/main/assets/index.html` holds the model. Its API: `predict`, `why`, `learn`, `refit`, `rankOf`, `encode`, `ctx`.
