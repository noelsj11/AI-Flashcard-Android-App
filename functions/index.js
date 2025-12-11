const functions = require("firebase-functions/v2");
const logger = require("firebase-functions/logger");
const fetch = require("node-fetch");

exports.generateFlashcards = functions.https.onRequest(
  {
    secrets: ["GEMINI_API_KEY"],
    cors: true,
  },
  async (req, res) => {
    try {
      const apiKey = process.env.GEMINI_API_KEY;

      if (!apiKey) {
        return res.status(500).json({ error: "Missing GEMINI_API_KEY" });
      }

      const text = req.body.text || "";
      if (!text.trim()) {
        return res.status(400).json({ error: "Empty text" });
      }

      const prompt = `
        Convert this text into STUDY FLASHCARDS.

        Return ONLY a JSON array:
        [
          {"question": "...", "answer": "..."},
          {"question": "...", "answer": "..."}
        ]

        Text: """${text}"""
      `;

      // ⭐ USE Gemini 2.5 Flash (AVAILABLE IN YOUR PROJECT)
      const url =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" +
        apiKey;

      const response = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [
            {
              parts: [{ text: prompt }],
            },
          ],
        }),
      });

      const data = await response.json();

      if (data.error) {
        return res.status(500).json({ error: data.error.message });
      }

      const output = data.candidates?.[0]?.content?.parts?.[0]?.text || "";

      res.json({ flashcards: output });

    } catch (err) {
      logger.error(err);
      res.status(500).json({ error: err.toString() });
    }
  }
);
