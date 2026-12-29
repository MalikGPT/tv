import { z } from "zod";

export const settingsSchema = z.object({
  model: z.string().max(200).default(""),
  personality: z.string().max(2000).default("You are Apple Assistant, a concise, friendly assistant on a television. Keep answers short and easy to listen to."),
  temperature: z.number().min(0).max(2).default(0.7),
  maxTokens: z.number().int().min(16).max(8192).default(512),
  historyEnabled: z.boolean().default(true),
  voiceEnabled: z.boolean().default(true),
  voiceId: z.string().max(200).default(""),
  speechRate: z.number().min(0.25).max(3).default(1),
  pitch: z.number().min(0.25).max(2).default(1),
  language: z.string().max(20).default(""),
  theme: z.enum(["light", "dark", "auto"]).default("auto"),
  wallpaper: z.string().max(200).default("aerial-coast"),
  accent: z.string().regex(/^#[0-9a-fA-F]{6}$/).default("#0a84ff"),
  animationIntensity: z.number().min(0).max(1).default(0.7),
});
export type Settings = z.infer<typeof settingsSchema>;
export const defaultSettings = (): Settings => settingsSchema.parse({});
