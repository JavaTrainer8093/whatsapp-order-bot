require("dotenv").config();

const axios = require("axios");
const qrcode = require("qrcode-terminal");
const { Client, LocalAuth } = require("whatsapp-web.js");

const apiBaseUrl = process.env.BOT_API_URL;
if (!apiBaseUrl) {
  console.error("BOT_API_URL is required.");
  process.exit(1);
}

const client = new Client({
  authStrategy: new LocalAuth(),
});

client.on("qr", (qr) => {
  qrcode.generate(qr, { small: true });
});

client.on("ready", () => {
  console.log("WhatsApp client is ready.");
});

client.on("message", async (message) => {
  if (message.fromMe) {
    return;
  }

  const body = (message.body || "").trim();
  if (!body) {
    return;
  }

  if (body.length > 200) {
    await message.reply("Message too long. Please send a shorter request.");
    return;
  }

  try {
    const response = await axios.post(
      `${apiBaseUrl.replace(/\/+$/, "")}/api/message`,
      {
        phone: message.from,
        message: body,
      },
      { timeout: 10000 }
    );

    const replyText =
      typeof response.data === "string"
        ? response.data
        : response.data?.response || "Thanks! We received your message.";

    await message.reply(replyText);
  } catch (error) {
    console.error("Failed to process message:", error.message);
    await message.reply("Sorry, I couldn't process your request right now.");
  }
});

client.initialize();
