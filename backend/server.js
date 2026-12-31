import express from "express";
import cors from "cors";
import helmet from "helmet";
import multer from "multer";
import { rateLimit } from "express-rate-limit";
import { fal } from "@fal-ai/client";

const app = express();
const port = Number(process.env.PORT || 8080);
const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 15 * 1024 * 1024, files: 2 },
  fileFilter: (_req, file, cb) => cb(null, ["image/jpeg", "image/png", "image/webp"].includes(file.mimetype))
});

fal.config({ credentials: process.env.FAL_KEY || "" });
app.use(helmet());
app.use(cors({ origin: process.env.ALLOWED_ORIGIN || "*" }));
app.use(express.json({ limit: "32kb" }));
app.use("/v1/", rateLimit({ windowMs: 60 * 1000, limit: 10, standardHeaders: true, legacyHeaders: false }));
app.use("/v1/", (req, res, next) => {
  const expected = process.env.APP_ACCESS_TOKEN;
  if (!expected) return res.status(503).json({ error: "Сервер ещё не настроен: отсутствует APP_ACCESS_TOKEN." });
  if (req.get("x-app-token") !== expected) return res.status(401).json({ error: "Неверный код доступа к AI-серверу." });
  next();
});

function promptText(value, fallback) {
  const valueText = String(value || fallback || "").trim();
  if (!valueText || valueText.length > 4000) {
    const error = new Error("Введите описание длиной до 4000 символов.");
    error.status = 400;
    throw error;
  }
  return valueText;
}

async function uploadImage(file) {
  if (!file) {
    const error = new Error("Фотография не получена.");
    error.status = 400;
    throw error;
  }
  const safeName = (file.originalname || "photo").replace(/[^a-zA-Z0-9._-]/g, "_");
  return fal.storage.upload(new File([file.buffer], safeName, { type: file.mimetype }));
}

async function editImages(files, prompt) {
  const imageUrls = await Promise.all(files.map(uploadImage));
  const result = await fal.subscribe("openai/gpt-image-2/edit", {
    input: {
      prompt,
      image_urls: imageUrls,
      quality: "high",
      output_format: "jpeg",
      num_images: 1
    }
  });
  const imageUrl = result?.data?.images?.[0]?.url;
  if (!imageUrl) throw new Error("AI-сервис не вернул готовое изображение.");
  return { imageUrl, model: "openai/gpt-image-2/edit" };
}

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "My AI Studio", aiConfigured: Boolean(process.env.FAL_KEY) });
});

app.post("/v1/image/edit", upload.array("images", 2), async (req, res, next) => {
  try {
    const files = req.files || [];
    if (!files.length) return res.status(400).json({ error: "Добавьте фотографию." });
    const prompt = promptText(req.body.prompt);
    res.json(await editImages(files, prompt));
  } catch (error) { next(error); }
});

app.post("/v1/image/enhance", upload.single("image"), async (req, res, next) => {
  try {
    const prompt = "Professionally enhance this photo: exposure, white balance, contrast, natural color, noise and sharpness. Preserve the exact identity, facial features, age, expression, body proportions, pose, clothing and all scene content. Do not beautify, redesign, replace or add people. " + String(req.body.prompt || "");
    res.json(await editImages([req.file], prompt));
  } catch (error) { next(error); }
});

app.post("/v1/video/animate", upload.single("image"), async (req, res, next) => {
  try {
    const imageUrl = await uploadImage(req.file);
    const prompt = promptText(req.body.prompt, "Subtle natural movement. Keep the person's identity and appearance consistent with the reference photo.");
    const result = await fal.subscribe("fal-ai/kling-video/v3/standard/image-to-video", {
      input: { start_image_url: imageUrl, prompt, duration: "5", generate_audio: false }
    });
    const videoUrl = result?.data?.video?.url;
    if (!videoUrl) throw new Error("AI-сервис не вернул готовое видео.");
    res.json({ videoUrl, model: "fal-ai/kling-video/v3/standard/image-to-video" });
  } catch (error) { next(error); }
});

app.use((error, _req, res, _next) => {
  console.error(error);
  const status = Number(error.status) || 502;
  res.status(status).json({ error: status === 502 ? "AI-задача не выполнена. Проверьте подключение и баланс сервиса." : error.message });
});

app.listen(port, "0.0.0.0", () => console.log(`My AI Studio API listening on ${port}`));
