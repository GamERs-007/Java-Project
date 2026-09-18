# BombCat 🐱💣

**Small paws. Big risks. Extremely questionable life choices.**

BombCat is a little Java card game I made in my spare time. The original plan was to draw cards, dodge a bomb, and call it a day. Somehow the cats now have hats, the bombs have animations, and the computer knows when your hand is worth stealing.

This is still a **just-for-fun side project**: a place to mess around with Java, game logic, pixel art, and the ancient programming tradition of adding “one more tiny feature.”

![The BombCat main menu](docs/images/menu.png)

## So, what am I doing here?

Stay alive. Everyone else would also like to do that, which is where the trouble starts.

- **Solo:** you versus one computer-controlled cat.
- **Party:** you versus two to four computer-controlled cats at the same table. Local play against bots; the cats have not learned networking.
- Dress up your cat, or hit **Random Outfit** and accept what the wardrobe has decided.
- Draw, peek, steal, swap, skip, and occasionally make a bomb someone else's problem.
- Be the last cat standing. A fancy hat does not count as armor.

![A four-cat game](docs/images/party.png)

## How to play without immediately becoming confetti

1. Choose **PLAY → SOLO / PARTY → customize your cat → READY**.
2. Everyone starts with **one Kit and one Skip (Catnap)**.
3. On your turn, play cards and draw in any order. Draw **at least one card** before pressing **END TURN**. Playing, stealing, or swapping does not count as drawing.
4. **Catnap skips your own turn** and ends it immediately, without a draw. It does not skip the next cat. That would be a different kind of rude.
5. Draw a **BombCat** and you have **15 seconds** to respond. The red border around its holder is the countdown.
6. Use **Kit** to defuse it, or **Pass the Bomb** to send it to the next living cat. Passing immediately ends your turn, keeps the remaining time, and can continue while somebody has a Pass card and the timer has not reached zero.
7. **Nine Lives** plays automatically when you have no Kit or Pass left; it also saves you when the timer reaches zero. No defense means an explosion. You can press **END TURN** to get it over with; bots do that themselves.

A defused bomb goes to the **bottom of the draw pile**. It has not forgiven you. It is simply waiting in line.

An ordinary BombCat draw ends your turn once resolved. **Double Trouble** is the exception: defusing a bomb on the first required draw still leaves a second draw to take. Passing the bomb ends your turn immediately. A forced draw normally returns play to the cat that caused it; passing moves play onward to the bomb receiver.

### A suspiciously tidy deck

After starting hands are dealt, the draw pile contains **10 cards per player**, with **20% BombCats**:

| Cats at the table | Cards in the pile | BombCats |
|---|---:|---:|
| 2 | 20 | 4 |
| 3 | 30 | 6 |
| 4 | 40 | 8 |
| 5 | 50 | 10 |

The displayed risk updates as cards leave or return to the pile. “Only 20%” is not a legally binding promise of a pleasant afternoon.

## The cards

| Card | What it does |
|---|---|
| **BombCat** 💣 | Starts a countdown. The cat is cute. The situation is not. |
| **Kit** 🧯 | Defuse the active bomb and return it to the bottom of the deck. |
| **Predict** 🔮 | Privately peek at the next card. Knowledge is power; panic is optional. |
| **Catnap / Skip** 💤 | End your own turn without drawing. A tactical nap. |
| **Pass the Bomb** 🫴 | Pass the bomb in the current direction and end your turn. |
| **Swap** 🔄 | Exchange your remaining hand with another cat. Spend Swap first. |
| **Steal** 🐾 | Pick a hidden card from another cat. Only the two involved players see what was taken. |
| **Reverse** ↩️ | Reverse play direction. Party only; two cats do not need a traffic system. |
| **Double Trouble** ✌️ | The next cat must draw twice before normal actions or ending their turn. Does not stack. |
| **Shuffle Chaos** 🌪️ | Shuffle the pile and clear predictions. Excellent for ruining a perfectly good plan. |
| **You, Draw Now!** 👉 | Make another cat draw immediately. Subtle diplomacy. |
| **Nine Lives** 💚 | An automatic last-chance save. Uses up the card, not eight spare cats. |
| **Bury the Top** 📦 | Move the top card face-down to a random interior spot. Requires at least three cards. |

Hands are grouped **green → yellow → red → blue → purple**. Hover a card for its rule. The rulebook has the full collection if you prefer studying before making bad decisions.

## Cats, but make them pixels

Upright ears, little paws, curled tails, and a wardrobe nobody supervised. The same cat style appears in player portraits, menus, card backs, and card illustrations.

![Coats, outfits, and the card collection](docs/images/cats.png)

There are animated card flights, private steal reveals, bomb returns, and small explosions at the unlucky cat's bomb icon. Reduced motion is available in the rulebook's **MOTION** button.

The bots use their own cards, private peeks, and public hand counts. They prefer swapping with a bigger hand and end their turns once the required draws are done. They cannot read your hidden cards. If they win, please blame probability before filing a conspiracy theory.

## Getting started

You'll need **JDK 17 or newer** and **Maven**. No game account, API key, or external AI service is needed to play.

```sh
git clone https://github.com/GamERs-007/BombCat.git
cd BombCat
mvn package
java -jar target/bombcat-ai-v2-1.0-SNAPSHOT.jar
```

On Windows, double-click **[Launch-BombCat.cmd](Launch-BombCat.cmd)** after building. It uses `JAVA_HOME` or Java on your `PATH`.

Prefer an IDE? Open **`pom.xml` as a Maven project** in IntelliJ IDEA, Eclipse, or VS Code, then run `com.bombcat.ui.SwingMain`.

The first Maven build needs internet access to fetch build/test dependencies. Playing the built game works offline. Restart an already-open game after rebuilding—it does not magically absorb new code through its whiskers.

## Under the hood

- **Java 17 + Swing / Java2D** for the desktop game.
- **Maven + JUnit 5** for building and tests.
- Separate rules and presentation, so drawing a frame does not draw a card.
- Cached pixel sprites and elapsed-time animation to keep the cats moving smoothly.
- Seeded simulations and older AI training experiments, because apparently “just for fun” now includes spreadsheets.

Run the tests:

```sh
mvn test
```

The current suite has **114 tests**, covering rules, bots, hidden information, card rendering, and UI flows. They cannot test whether passing a bomb to a cat in a cowboy hat is morally acceptable.

The original console-era files remain in `src/Main.java` and `src/BombCatGame.java`. The current game lives under `src/main/java/com/bombcat/`; tests live under `src/test/java/com/bombcat/`.

## Why does this exist?

Same reason as the original version: spare time, Java practice, and curiosity about card-game mechanics. The old README listed a GUI, more cards, smarter opponents, and animations as possible future improvements. Those happened. Scope control did not.

Things I might play with next: sound effects, difficulty options, and whatever seems funny on a free weekend. This is a hobby project, not a solemn promise to ship a cat-based software platform.

## Learning project

As in the original README, this project is intended for learning and personal use. No separate open-source license is included at the moment.

---

**Made with caffeine, randomness, and dangerous cats. 🐱💣**
