// Cloudflare Worker: recebe WAV e devolve {"text": "..."} usando Whisper (Workers AI)
export default {
  async fetch(req, env) {
    if (req.method !== "POST") return new Response("ok");
    const bytes = new Uint8Array(await req.arrayBuffer());
    let bin = "";
    for (let i = 0; i < bytes.length; i += 0x8000) bin += String.fromCharCode(...bytes.subarray(i, i + 0x8000));
    const r = await env.AI.run("@cf/openai/whisper-large-v3-turbo", { audio: btoa(bin), language: "pt" });
    return Response.json({ text: r.text || "" });
  },
};
