package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.graphics.toColorInt
import com.example.apk.SourceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates genuine starter HTML, ZIP, or PDF source files inside cacheDir
 * when the user explicitly taps the "Shablon yaratish" button in Step 1.
 */
object StarterPayloads {

    suspend fun createStarterFile(
        context: Context,
        mode: SourceMode,
    ): PickedFileMeta = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "starters").apply { mkdirs() }
        val file = when (mode) {
            SourceMode.HTML -> createHtmlStarter(dir)
            SourceMode.ZIP -> createZipStarter(dir)
            SourceMode.PDF -> createPdfStarter(dir)
        }
        PickedFileMeta(
            uri = Uri.fromFile(file),
            displayName = file.name,
            sizeBytes = file.length(),
        )
    }

    private fun createHtmlStarter(dir: File): File {
        val file = File(dir, "salom_ilova.html")
        val html = """
            <!doctype html>
            <html lang="uz">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>Salom Ilova</title>
              <style>
                * { box-sizing: border-box; margin: 0; padding: 0; }
                body {
                  min-height: 100vh;
                  display: flex;
                  align-items: center;
                  justify-content: center;
                  font-family: system-ui, -apple-system, sans-serif;
                  background: radial-gradient(circle at top, #115e59, #0f172a 65%);
                  color: #f8fafc;
                  padding: 24px;
                }
                .card {
                  width: 100%;
                  max-width: 360px;
                  background: rgba(30, 41, 59, 0.85);
                  border: 1px solid rgba(45, 212, 191, 0.35);
                  border-radius: 24px;
                  padding: 28px;
                  text-align: center;
                  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.45);
                }
                h1 { font-size: 24px; margin-bottom: 8px; }
                p { color: #cbd5e1; font-size: 14px; line-height: 1.5; margin-bottom: 24px; }
                .count { font-size: 56px; font-weight: 800; color: #2dd4bf; margin: 12px 0 24px; }
                button {
                  width: 100%;
                  padding: 16px;
                  border: none;
                  border-radius: 16px;
                  background: linear-gradient(135deg, #14b8a6, #0d9488);
                  color: #042f2e;
                  font-weight: 700;
                  font-size: 16px;
                  cursor: pointer;
                }
                .reset { margin-top: 10px; background: rgba(255,255,255,0.08); color: #e2e8f0; }
              </style>
            </head>
            <body>
              <div class="card">
                <h1>Salom, Android!</h1>
                <p>Ushbu ilova Fayl2APK orqali 100% oflayn HTML faylidan yig'ilgan.</p>
                <div class="count" id="num">0</div>
                <button onclick="inc()">+1 Qo'shish</button>
                <button class="reset" onclick="rst()">Nolga tushirish</button>
              </div>
              <script>
                let n = Number(localStorage.getItem('cnt') || 0);
                const el = document.getElementById('num');
                el.textContent = n;
                function inc() { n++; el.textContent = n; localStorage.setItem('cnt', n); }
                function rst() { n = 0; el.textContent = n; localStorage.setItem('cnt', n); }
              </script>
            </body>
            </html>
        """.trimIndent()
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    private fun createZipStarter(dir: File): File {
        val file = File(dir, "mini_sayt.zip")
        val indexHtml = """
            <!doctype html>
            <html lang="uz">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>Mini Sayt</title>
              <link rel="stylesheet" href="css/style.css" />
            </head>
            <body>
              <main class="wrap">
                <span class="badge">ZIP • Oflayn Veb-Ilova</span>
                <h1>Mening Mini Saytim</h1>
                <p>CSS, JavaScript va bir nechta sahifalar bitta APK ichida ishlamoqda.</p>
                <div class="actions">
                  <button id="themeBtn">Mavzuni almashtirish</button>
                  <a href="about.html">Haqida →</a>
                </div>
              </main>
              <script src="js/app.js"></script>
            </body>
            </html>
        """.trimIndent()

        val aboutHtml = """
            <!doctype html>
            <html lang="uz">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>Haqida</title>
              <link rel="stylesheet" href="css/style.css" />
            </head>
            <body>
              <main class="wrap">
                <span class="badge">2-sahifa</span>
                <h1>Hammasi oflayn!</h1>
                <p>Internet bo'lmaganda ham rasmlar, stillar va skriptlar tezkor ishlaydi.</p>
                <a href="index.html">← Bosh sahifaga</a>
              </main>
            </body>
            </html>
        """.trimIndent()

        val styleCss = """
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body {
              min-height: 100vh; display: flex; align-items: center; justify-content: center;
              font-family: system-ui, sans-serif; padding: 24px;
              background: #0f172a; color: #f8fafc; transition: background 0.3s, color 0.3s;
            }
            body.light { background: #f8fafc; color: #0f172a; }
            .wrap { max-width: 400px; width: 100%; border: 1px solid rgba(99,102,241,0.4);
              padding: 28px; border-radius: 24px; background: rgba(79,70,229,0.12); }
            .badge { display: inline-block; padding: 6px 12px; border-radius: 99px;
              background: #4f46e5; color: #fff; font-size: 12px; font-weight: 700; margin-bottom: 16px; }
            h1 { font-size: 26px; margin-bottom: 10px; }
            p { opacity: 0.85; line-height: 1.6; margin-bottom: 24px; }
            .actions { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
            button, a {
              padding: 12px 18px; border-radius: 12px; font-weight: 700; text-decoration: none;
              font-size: 14px; border: none; cursor: pointer;
            }
            button { background: #6366f1; color: white; }
            a { background: rgba(255,255,255,0.12); color: inherit; }
        """.trimIndent()

        val appJs = """
            const btn = document.getElementById('themeBtn');
            if (btn) btn.addEventListener('click', () => document.body.classList.toggle('light'));
        """.trimIndent()

        ZipOutputStream(FileOutputStream(file)).use { zos ->
            listOf(
                "index.html" to indexHtml,
                "about.html" to aboutHtml,
                "css/style.css" to styleCss,
                "js/app.js" to appJs,
            ).forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return file
    }

    private fun createPdfStarter(dir: File): File {
        val file = File(dir, "qollanma_namuna.pdf")
        val doc = PdfDocument()
        val pages = listOf(
            "1-bob: Fayl2APK PDF Ilovasi" to listOf(
                "Ushbu hujjat Androidning haqiqiy PdfDocument vositasi",
                "yordamida yaratildi va APK ichiga joylanadi.",
                "",
                "• 9:16 (tik), 16:9 (yotiq) va Avto rejim",
                "• Cheksiz oflayn o'qish va kattalashtirish",
                "• Sahifalar orasida tezkor o'tish",
            ),
            "2-bob: Foydalanish Qulayliklari" to listOf(
                "Kitoblar, darsliklar, menyular va shartnomalarni",
                "alohida Android ilova sifatida do'stlaringizga",
                "yoki o'quvchilaringizga ulashishingiz mumkin.",
                "",
                "Tayyorlangan APK internet talab qilmaydi!",
            ),
        )

        pages.forEachIndexed { idx, (heading, lines) ->
            val info = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
            val page = doc.startPage(info)
            val canvas: Canvas = page.canvas

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#0F172A".toColorInt() }
            canvas.drawRect(RectF(0f, 0f, 595f, 120f), headerPaint)

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#14B8A6".toColorInt() }
            canvas.drawRect(RectF(0f, 120f, 595f, 128f), accentPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(heading, 40f, 72f, titlePaint)

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = "#1E293B".toColorInt()
                textSize = 16f
            }
            var y = 190f
            for (line in lines) {
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 30f
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = "#64748B".toColorInt()
                textSize = 12f
            }
            canvas.drawText("Fayl2APK • Sahifa ${idx + 1} / ${pages.size}", 40f, 800f, footerPaint)
            doc.finishPage(page)
        }

        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
