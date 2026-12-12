import * as pdfjsLib from "./pdfjs/pdf.mjs";

window.pdfjsLib = pdfjsLib;
pdfjsLib.GlobalWorkerOptions.workerSrc = new URL("./pdfjs/pdf.worker.mjs", import.meta.url).toString();

const engine = document.createElement("script");
engine.src = "./kookit.min.js";
engine.onload = () => window.dispatchEvent(new Event("kookit-ready"));
engine.onerror = () => {
  const loading = document.getElementById("loading");
  if (loading) loading.textContent = "موتور کتاب‌خوان بارگذاری نشد.";
};
document.head.appendChild(engine);
