package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.example.data.Collaborator
import com.example.data.Company
import com.example.data.Occurrence
import com.example.data.Epi
import com.example.data.EpiDelivery
import com.example.data.Aso
import com.example.data.Inspection
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {

    fun exportCollaboratorReport(
        context: Context,
        company: Company,
        collaborator: Collaborator,
        occurrences: List<Occurrence>
    ) {
        try {
            val pdfDocument = PdfDocument()
            
            // Standard A4 values in points: 595 width x 842 height
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Paint definitions
            val titlePaint = Paint().apply {
                color = Color.rgb(18, 102, 60) // Deep Safety Green
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val subtitlePaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }

            val sectionPaint = Paint().apply {
                color = Color.rgb(18, 102, 60)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val labelPaint = Paint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 51, 51)
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val borderPaint = Paint().apply {
                color = Color.rgb(200, 200, 200)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }

            val highlightBgPaint = Paint().apply {
                color = Color.rgb(240, 248, 244) // Soft green tint
                style = Paint.Style.FILL
            }

            val dividerPaint = Paint().apply {
                color = Color.rgb(220, 220, 220)
                style = Paint.Style.STROKE
                strokeWidth = 0.5f
            }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2) // 515 pts

            // --- HEADER ---
            canvas.drawText("RELATÓRIO DE SEGURANÇA E SAÚDE NO TRABALHO", marginX, currentY, titlePaint)
            currentY += 18f
            
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            canvas.drawText("Gerado automaticamente em ${sdf.format(Date())} por Priorize SST", marginX, currentY, subtitlePaint)
            currentY += 25f

            // Top Header decorative line
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 3f, Paint().apply {
                color = Color.rgb(18, 102, 60)
                style = Paint.Style.FILL
            })
            currentY += 20f

            // --- COMPANY BLOCK ---
            canvas.drawText("1. DADOS DA EMPRESA", marginX, currentY, sectionPaint)
            currentY += 15f
            
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            
            // Draw contents inside the box
            val contentY = currentY + 15f
            canvas.drawText("Razão Social: ", marginX + 10f, contentY, labelPaint)
            canvas.drawText(company.name, marginX + 80f, contentY, bodyPaint)
            
            canvas.drawText("CNPJ: ", marginX + 300f, contentY, labelPaint)
            canvas.drawText(company.cnpj, marginX + 340f, contentY, bodyPaint)

            canvas.drawText("Endereço: ", marginX + 10f, contentY + 18f, labelPaint)
            canvas.drawText(company.address, marginX + 80f, contentY + 18f, bodyPaint)

            canvas.drawText("Setor/Ramo: ", marginX + 300f, contentY + 18f, labelPaint)
            canvas.drawText(company.sector, marginX + 370f, contentY + 18f, bodyPaint)
            
            currentY += 65f

            // --- COLLABORATOR BLOCK ---
            canvas.drawText("2. DADOS DO COLABORADOR", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 80f, borderPaint)
            
            val collabContentY = currentY + 15f
            // Row 1
            canvas.drawText("Nome Completo: ", marginX + 10f, collabContentY, labelPaint)
            canvas.drawText(collaborator.name, marginX + 90f, collabContentY, bodyPaint)

            canvas.drawText("Matrícula: ", marginX + 300f, collabContentY, labelPaint)
            canvas.drawText(collaborator.registration.ifEmpty { "N/A" }, marginX + 360f, collabContentY, bodyPaint)

            // Row 2
            canvas.drawText("Cargo: ", marginX + 10f, collabContentY + 18f, labelPaint)
            canvas.drawText(collaborator.role, marginX + 90f, collabContentY + 18f, bodyPaint)

            canvas.drawText("Setor: ", marginX + 300f, collabContentY + 18f, labelPaint)
            canvas.drawText(collaborator.sector.ifEmpty { "Não Definido" }, marginX + 360f, collabContentY + 18f, bodyPaint)

            // Row 3
            canvas.drawText("CPF: ", marginX + 10f, collabContentY + 36f, labelPaint)
            canvas.drawText(collaborator.cpf, marginX + 90f, collabContentY + 36f, bodyPaint)

            canvas.drawText("Admissão: ", marginX + 300f, collabContentY + 36f, labelPaint)
            canvas.drawText(collaborator.admissionDate, marginX + 360f, collabContentY + 36f, bodyPaint)

            // Row 4
            canvas.drawText("Gênero: ", marginX + 10f, collabContentY + 54f, labelPaint)
            canvas.drawText(collaborator.gender.ifEmpty { "N/A" }, marginX + 90f, collabContentY + 54f, bodyPaint)

            canvas.drawText("Nascimento: ", marginX + 180f, collabContentY + 54f, labelPaint)
            canvas.drawText(collaborator.birthDate.ifEmpty { "N/A" }, marginX + 250f, collabContentY + 54f, bodyPaint)

            canvas.drawText("Situação: ", marginX + 300f, collabContentY + 54f, labelPaint)
            canvas.drawText(collaborator.status, marginX + 360f, collabContentY + 54f, bodyPaint)

            currentY += 100f

            // --- SUMMARY STATS ---
            val totalOccurrences = occurrences.size
            val activeOffs = occurrences.sumOf { it.daysOff }
            val medicalAttentionCount = occurrences.count { it.medicalAttention }

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 40f, highlightBgPaint)
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 40f, borderPaint)
            
            val statsY = currentY + 24f
            canvas.drawText("Total de Ocorrências: $totalOccurrences", marginX + 15f, statsY, labelPaint.apply { textSize = 11f })
            canvas.drawText("Afastamentos Totais: $activeOffs dias", marginX + 180f, statsY, labelPaint.apply { textSize = 11f })
            canvas.drawText("Atendimentos Médicos: $medicalAttentionCount", marginX + 350f, statsY, labelPaint.apply { textSize = 11f })
            
            currentY += 60f

            // Restore label paint text size
            labelPaint.textSize = 10f

            // --- OCCURRENCES LIST ---
            canvas.drawText("3. REGISTROS DE OCORRÊNCIAS / ACIDENTES", marginX, currentY, sectionPaint)
            currentY += 20f

            if (occurrences.isEmpty()) {
                canvas.drawText("Nenhuma ocorrência ou acidente registrado para este colaborador.", marginX + 10f, currentY + 10f, bodyPaint)
            } else {
                for ((index, item) in occurrences.withIndex()) {
                    // Check if y is approaching the bottom of A4 page (A4 has 842 height, leave margin)
                    if (currentY > pageHeight - 120f) {
                        pdfDocument.finishPage(page)
                        // Make a new page
                        val newPageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 2).create()
                        val newPage = pdfDocument.startPage(newPageInfo)
                        val newCanvas = newPage.canvas
                        
                        // Copy headers slightly
                        newCanvas.drawText("Priorize SST - Relatório de Ocorrências (Continuação)", marginX, 35f, subtitlePaint)
                        newCanvas.drawRect(marginX, 42f, marginX + contentWidth, 44f, dividerPaint)
                        
                        currentY = 60f
                        drawOccurrenceItem(newPage.canvas, item, index + 1, marginX, contentWidth, labelPaint, bodyPaint, borderPaint, dividerPaint, highlightBgPaint)
                    } else {
                        drawOccurrenceItem(canvas, item, index + 1, marginX, contentWidth, labelPaint, bodyPaint, borderPaint, dividerPaint, highlightBgPaint)
                    }
                    
                    // Approximate height of an item is approx 100-130 points
                    currentY += 120f
                }
            }

            // Draw a subtle footer
            val footerY = pageHeight - 35f
            canvas.drawRect(marginX, footerY - 5f, marginX + contentWidth, footerY - 4f, dividerPaint)
            canvas.drawText("Fim do documento - Gerado e assinado digitalmente via Priorize SST - www.priorizesst.com", marginX, footerY + 10f, subtitlePaint.apply { textSize = 8f })

            pdfDocument.finishPage(page)

            // Save the document to cache directory for sharing
            val fileName = "PriorizeSST_Ocorrencias_${collaborator.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
            val targetFile = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(targetFile)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            sharePdfFile(context, targetFile, "Compartilhar Relatório de Ocorrências")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Falha ao gerar relatório: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportEpiDeliverySheet(
        context: Context,
        company: Company,
        collaborator: Collaborator,
        deliveries: List<Pair<EpiDelivery, Epi>>,
        collaboratorSignature: Boolean = true,
        responsibleSignature: Boolean = true,
        shareOnly: Boolean = false,
        collaboratorSignaturePaths: List<List<Pair<Float, Float>>>? = null,
        responsibleSignaturePaths: List<List<Pair<Float, Float>>>? = null
    ) {
        try {
            val pdfDocument = PdfDocument()
            
            // Standard A4 values in points: 595 width x 842 height
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Paints
            val titlePaint = Paint().apply {
                color = Color.rgb(44, 62, 80) // Dark Blue Gray for formal look
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val subtitlePaint = Paint().apply {
                color = Color.rgb(127, 140, 141)
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val labelPaint = Paint().apply {
                color = Color.BLACK
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 51, 51)
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val borderPaint = Paint().apply {
                color = Color.rgb(180, 180, 180)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }

            val tableHeaderPaint = Paint().apply {
                color = Color.rgb(236, 240, 241)
                style = Paint.Style.FILL
            }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2) // 515 pts

            // --- HEADER ---
            canvas.drawText("FICHA DE REGISTRO E ENTREGA DE EPI", marginX, currentY, titlePaint)
            currentY += 15f
            canvas.drawText("De acordo com a Norma Regulamentadora NR-06 (Portaria SIT n.º 292)", marginX, currentY, subtitlePaint)
            currentY += 20f

            // Decorative line
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 2f, Paint().apply {
                color = Color.rgb(44, 62, 80)
                style = Paint.Style.FILL
            })
            currentY += 15f

            // --- COMPANY & COLLABORATOR BLOCK COMBO ---
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 110f, borderPaint)
            
            // Background for section headers
            val bgSecPaint = Paint().apply {
                color = Color.rgb(245, 247, 250)
                style = Paint.Style.FILL
            }
            canvas.drawRect(marginX + 1f, currentY + 1f, marginX + contentWidth - 1f, currentY + 20f, bgSecPaint)
            canvas.drawText("DADOS IDENTIFICADORES (EMPRESA E COLABORADOR)", marginX + 10f, currentY + 14f, labelPaint)
            
            // Details
            val infoY = currentY + 36f
            canvas.drawText("Razão Social: ", marginX + 10f, infoY, labelPaint)
            canvas.drawText(company.name, marginX + 80f, infoY, bodyPaint)

            canvas.drawText("CNPJ / CEI: ", marginX + 300f, infoY, labelPaint)
            canvas.drawText(company.cnpj, marginX + 340f, infoY, bodyPaint)

            canvas.drawText("Colaborador: ", marginX + 10f, infoY + 18f, labelPaint)
            canvas.drawText(collaborator.name, marginX + 80f, infoY + 18f, bodyPaint)

            canvas.drawText("CPF: ", marginX + 300f, infoY + 18f, labelPaint)
            canvas.drawText(collaborator.cpf, marginX + 330f, infoY + 18f, bodyPaint)

            canvas.drawText("Cargo: ", marginX + 10f, infoY + 36f, labelPaint)
            canvas.drawText(collaborator.role, marginX + 80f, infoY + 36f, bodyPaint)

            canvas.drawText("Setor: ", marginX + 300f, infoY + 36f, labelPaint)
            canvas.drawText(collaborator.sector.ifEmpty { "Geral" }, marginX + 340f, infoY + 36f, bodyPaint)

            canvas.drawText("Admissão: ", marginX + 10f, infoY + 54f, labelPaint)
            canvas.drawText(collaborator.admissionDate, marginX + 80f, infoY + 54f, bodyPaint)

            canvas.drawText("Matrícula: ", marginX + 300f, infoY + 54f, labelPaint)
            canvas.drawText(collaborator.registration.ifEmpty { "N/A" }, marginX + 350f, infoY + 54f, bodyPaint)

            currentY += 125f

            // --- LEGAL DECLARATION ---
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 65f, borderPaint)
            
            canvas.drawRect(marginX + 1f, currentY + 1f, marginX + contentWidth - 1f, currentY + 20f, bgSecPaint)
            canvas.drawText("TERMO DE RESPONSABILIDADE E DECLARAÇÃO", marginX + 10f, currentY + 14f, labelPaint)

            val statementPaint = Paint().apply {
                color = Color.rgb(80, 80, 80)
                textSize = 7.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }
            
            val line1 = "Declaro ter recebido da empresa os EPIs constantes desta ficha, devidamente higienizados e em perfeitas condições de uso,"
            val line2 = "comprometendo-me a utilizá-los adequadamente durante minhas atividades, zelar por sua conservação, e comunicar imediatamente"
            val line3 = "qualquer alteração que o torne impróprio para uso, ciente do art. 21 da Lei n.º 6.514/1977 e das obrigações da NR-01 e NR-06."
            
            canvas.drawText(line1, marginX + 10f, currentY + 34f, statementPaint)
            canvas.drawText(line2, marginX + 10f, currentY + 44f, statementPaint)
            canvas.drawText(line3, marginX + 10f, currentY + 54f, statementPaint)

            currentY += 80f

            // --- DELIVERED EPIS TABLE ---
            canvas.drawText("RELAÇÃO DE EQUIPAMENTOS ENTREGUES", marginX, currentY, labelPaint.apply { textSize = 10f })
            currentY += 10f

            // Table borders
            val tableHeight = 220f
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + tableHeight, borderPaint)
            
            // Header Background
            canvas.drawRect(marginX + 1f, currentY + 1f, marginX + contentWidth - 1f, currentY + 20f, tableHeaderPaint)
            
            // Header columns label
            val colXDate = marginX + 10f
            val colXDescription = marginX + 80f
            val colXCA = marginX + 270f
            val colXQty = marginX + 330f
            val colXSign = marginX + 370f

            canvas.drawText("DATA", colXDate, currentY + 13f, labelPaint)
            canvas.drawText("EPI / DESCRIÇÃO", colXDescription, currentY + 13f, labelPaint)
            canvas.drawText("C.A.", colXCA, currentY + 13f, labelPaint)
            canvas.drawText("QTD", colXQty, currentY + 13f, labelPaint)
            canvas.drawText("ASSINATURA", colXSign, currentY + 13f, labelPaint)

            // Divider lines vertical for the table
            val colLineCA = marginX + 260f
            val colLineQty = marginX + 320f
            val colLineSign = marginX + 360f
            
            var rowY = currentY + 20f
            
            // Horizontal line separating header
            canvas.drawLine(marginX, rowY, marginX + contentWidth, rowY, borderPaint)

            if (deliveries.isEmpty()) {
                canvas.drawText("Nenhum EPI entregue registrado para este colaborador.", marginX + 15f, rowY + 15f, bodyPaint)
            } else {
                for (item in deliveries.take(8)) { // limit to 8 to fit nicely in 1 page
                    val delivery = item.first
                    val epi = item.second

                    canvas.drawText(delivery.deliveryDate, colXDate, rowY + 14f, bodyPaint)
                    
                    // Name truncate to avoid spill
                    val epiName = if (epi.name.length > 33) epi.name.take(30) + "..." else epi.name
                    canvas.drawText(epiName, colXDescription, rowY + 14f, bodyPaint)
                    
                    canvas.drawText(epi.ca, colXCA, rowY + 14f, bodyPaint)
                    canvas.drawText("${delivery.quantity}", colXQty, rowY + 14f, bodyPaint)
                    canvas.drawText(delivery.receiverSignatureType, colXSign, rowY + 14f, bodyPaint)

                    rowY += 22f
                    canvas.drawLine(marginX, rowY, marginX + contentWidth, rowY, Paint().apply {
                        color = Color.rgb(220, 220, 220)
                        strokeWidth = 0.5f
                    })
                }
            }

            // Draw vertical column grid lines for table
            canvas.drawLine(colXDescription - 10f, currentY, colXDescription - 10f, currentY + tableHeight, borderPaint)
            canvas.drawLine(colLineCA, currentY, colLineCA, currentY + tableHeight, borderPaint)
            canvas.drawLine(colLineQty, currentY, colLineQty, currentY + tableHeight, borderPaint)
            canvas.drawLine(colLineSign, currentY, colLineSign, currentY + tableHeight, borderPaint)

            currentY += tableHeight + 30f

            // --- SIGNATURE REGION ---
            val sigLineY = currentY + 30f
            if (collaboratorSignature) {
                if (!collaboratorSignaturePaths.isNullOrEmpty()) {
                    val allPoints = collaboratorSignaturePaths.flatten()
                    if (allPoints.isNotEmpty()) {
                        val minX = allPoints.minOf { it.first }
                        val maxX = allPoints.maxOf { it.first }
                        val minY = allPoints.minOf { it.second }
                        val maxY = allPoints.maxOf { it.second }
                        
                        val width = maxX - minX
                        val height = maxY - minY
                        
                        val targetWidth = 160f
                        val targetHeight = 40f
                        
                        val startPDFX = marginX + 40f
                        val startPDFY = sigLineY - 45f
                        
                        val sigPathPaint = Paint().apply {
                            color = Color.rgb(10, 50, 150) // Professional navy blue pen ink
                            strokeWidth = 1.8f
                            style = Paint.Style.STROKE
                            isAntiAlias = true
                            strokeJoin = Paint.Join.ROUND
                            strokeCap = Paint.Cap.ROUND
                        }
                        
                        for (path in collaboratorSignaturePaths) {
                            if (path.isEmpty()) continue
                            if (path.size == 1) {
                                val p = path[0]
                                val xNorm = if (width > 0) (p.first - minX) / width else 0.5f
                                val yNorm = if (height > 0) (p.second - minY) / height else 0.5f
                                val pdfX = startPDFX + xNorm * targetWidth
                                val pdfY = startPDFY + yNorm * targetHeight
                                canvas.drawPoint(pdfX, pdfY, sigPathPaint)
                            } else {
                                for (i in 0 until path.size - 1) {
                                    val p1 = path[i]
                                    val p2 = path[i + 1]
                                    
                                    val x1Norm = if (width > 0) (p1.first - minX) / width else 0.5f
                                    val y1Norm = if (height > 0) (p1.second - minY) / height else 0.5f
                                    val x2Norm = if (width > 0) (p2.first - minX) / width else 0.5f
                                    val y2Norm = if (height > 0) (p2.second - minY) / height else 0.5f
                                    
                                    val pdfX1 = startPDFX + x1Norm * targetWidth
                                    val pdfY1 = startPDFY + y1Norm * targetHeight
                                    val pdfX2 = startPDFX + x2Norm * targetWidth
                                    val pdfY2 = startPDFY + y2Norm * targetHeight
                                    
                                    canvas.drawLine(pdfX1, pdfY1, pdfX2, pdfY2, sigPathPaint)
                                }
                            }
                        }
                    }
                }

                canvas.drawLine(marginX + 20f, sigLineY, marginX + 220f, sigLineY, Paint().apply { color = Color.BLACK; strokeWidth = 0.8f })
                canvas.drawText("Assinatura do Colaborador", marginX + 50f, sigLineY + 12f, labelPaint)
                canvas.drawText("CPF: ${collaborator.cpf}", marginX + 70f, sigLineY + 22f, subtitlePaint)
            } else {
                canvas.drawText("[Assinatura Digital Dispensada]", marginX + 40f, sigLineY + 12f, subtitlePaint)
            }

            if (responsibleSignature) {
                if (!responsibleSignaturePaths.isNullOrEmpty()) {
                    val allPoints = responsibleSignaturePaths.flatten()
                    if (allPoints.isNotEmpty()) {
                        val minX = allPoints.minOf { it.first }
                        val maxX = allPoints.maxOf { it.first }
                        val minY = allPoints.minOf { it.second }
                        val maxY = allPoints.maxOf { it.second }
                        
                        val width = maxX - minX
                        val height = maxY - minY
                        
                        val targetWidth = 160f
                        val targetHeight = 40f
                        
                        val startPDFX = marginX + 300f
                        val startPDFY = sigLineY - 45f
                        
                        val sigPathPaint = Paint().apply {
                            color = Color.rgb(10, 50, 150) // Professional navy blue pen ink
                            strokeWidth = 1.8f
                            style = Paint.Style.STROKE
                            isAntiAlias = true
                            strokeJoin = Paint.Join.ROUND
                            strokeCap = Paint.Cap.ROUND
                        }
                        
                        for (path in responsibleSignaturePaths) {
                            if (path.isEmpty()) continue
                            if (path.size == 1) {
                                val p = path[0]
                                val xNorm = if (width > 0) (p.first - minX) / width else 0.5f
                                val yNorm = if (height > 0) (p.second - minY) / height else 0.5f
                                val pdfX = startPDFX + xNorm * targetWidth
                                val pdfY = startPDFY + yNorm * targetHeight
                                canvas.drawPoint(pdfX, pdfY, sigPathPaint)
                            } else {
                                for (i in 0 until path.size - 1) {
                                    val p1 = path[i]
                                    val p2 = path[i + 1]
                                    
                                    val x1Norm = if (width > 0) (p1.first - minX) / width else 0.5f
                                    val y1Norm = if (height > 0) (p1.second - minY) / height else 0.5f
                                    val x2Norm = if (width > 0) (p2.first - minX) / width else 0.5f
                                    val y2Norm = if (height > 0) (p2.second - minY) / height else 0.5f
                                    
                                    val pdfX1 = startPDFX + x1Norm * targetWidth
                                    val pdfY1 = startPDFY + y1Norm * targetHeight
                                    val pdfX2 = startPDFX + x2Norm * targetWidth
                                    val pdfY2 = startPDFY + y2Norm * targetHeight
                                    
                                    canvas.drawLine(pdfX1, pdfY1, pdfX2, pdfY2, sigPathPaint)
                                }
                            }
                        }
                    }
                }

                canvas.drawLine(marginX + 280f, sigLineY, marginX + 480f, sigLineY, Paint().apply { color = Color.BLACK; strokeWidth = 0.8f })
                canvas.drawText("Responsável p/ SST (Empresa)", marginX + 300f, sigLineY + 12f, labelPaint)
                canvas.drawText("Priorize SST - Sistema", marginX + 335f, sigLineY + 22f, subtitlePaint)
            } else {
                canvas.drawText("[Assinatura do SST Dispensada]", marginX + 300f, sigLineY + 12f, subtitlePaint)
            }

            // Draw a footer
            val footerY = pageHeight - 35f
            canvas.drawRect(marginX, footerY - 5f, marginX + contentWidth, footerY - 4f, Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 0.5f })
            canvas.drawText("Ficha emitida via Priorize SST em ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())} • Assinada eletronicamente", marginX, footerY + 10f, subtitlePaint.apply { textSize = 7.5f })

            pdfDocument.finishPage(page)

            val fileName = "Ficha_EPI_${collaborator.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"

            if (shareOnly) {
                val cacheDir = context.cacheDir
                val targetFile = File(cacheDir, fileName)
                val outputStream = FileOutputStream(targetFile)
                pdfDocument.writeTo(outputStream)
                outputStream.close()
                pdfDocument.close()

                val authority = "${context.packageName}.fileprovider"
                val uri = androidx.core.content.FileProvider.getUriForFile(context, authority, targetFile)

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Ficha de EPI - ${collaborator.name}")
                    putExtra(Intent.EXTRA_TEXT, "Segue em anexo a Ficha de EPI gerada pelo aplicativo Priorize SST.")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                val chooser = Intent.createChooser(shareIntent, "Enviar Ficha de EPI").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PriorizeSST")
                    }
                    
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    if (uri != null) {
                        val outputStream: OutputStream? = resolver.openOutputStream(uri)
                        if (outputStream != null) {
                            pdfDocument.writeTo(outputStream)
                            outputStream.close()
                            Toast.makeText(context, "Ficha de EPI salva em Downloads/PriorizeSST", Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    val sstDir = File(downloadsDir, "PriorizeSST")
                    if (!sstDir.exists()) sstDir.mkdirs()
                    val targetFile = File(sstDir, fileName)
                    val outputStream = FileOutputStream(targetFile)
                    pdfDocument.writeTo(outputStream)
                    outputStream.close()
                    Toast.makeText(context, "Ficha de EPI salva em ${targetFile.absolutePath}", Toast.LENGTH_LONG).show()
                }
                pdfDocument.close()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Erro ao gerar Ficha de EPI: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    // A more localized helper that draws inside the list context
    private fun drawOccurrenceItem(
        canvas: Canvas,
        item: Occurrence,
        number: Int,
        startX: Float,
        contentWidth: Float,
        labelPaint: Paint,
        bodyPaint: Paint,
        borderPaint: Paint,
        dividerPaint: Paint,
        bgPaint: Paint
    ) {
        // Let's draw structured content
        val itemHeight = 110f
        
        // Solid green top border to organize
        canvas.drawRect(startX, scrollYOffset, startX + contentWidth, scrollYOffset + 18f, bgPaint)
        canvas.drawRect(startX, scrollYOffset, startX + contentWidth, scrollYOffset + itemHeight, borderPaint)
        
        // Item Header (ID & Type)
        canvas.drawText("OCORRÊNCIA #$number: ${item.type.uppercase(Locale.getDefault())}", startX + 10f, scrollYOffset + 13f, labelPaint.apply { color = Color.rgb(18, 102, 60) })
        
        var textY = scrollYOffset + 32f
        labelPaint.color = Color.BLACK
        
        canvas.drawText("Data/Horário: ", startX + 10f, textY, labelPaint)
        canvas.drawText("${item.date} às ${item.time}", startX + 80f, textY, bodyPaint)

        canvas.drawText("Setor/Local: ", startX + 260f, textY, labelPaint)
        canvas.drawText(item.local, startX + 320f, textY, bodyPaint)

        textY += 16f
        canvas.drawText("Gravidade: ", startX + 10f, textY, labelPaint)
        canvas.drawText(item.severity, startX + 80f, textY, bodyPaint)

        canvas.drawText("Atend. Médico: ", startX + 170f, textY, labelPaint)
        canvas.drawText(if (item.medicalAttention) "Sim" else "Não", startX + 245f, textY, bodyPaint)

        canvas.drawText("Dias Afastado: ", startX + 310f, textY, labelPaint)
        canvas.drawText("${item.daysOff} dia(s)", startX + 385f, textY, bodyPaint)

        // Description (with simple text capping/wrapping to avoid spill)
        textY += 16f
        canvas.drawText("Descrição: ", startX + 10f, textY, labelPaint)
        val shortDesc = if (item.description.length > 80) item.description.take(77) + "..." else item.description
        canvas.drawText(shortDesc, startX + 80f, textY, bodyPaint)

        // Correction Measures
        textY += 16f
        canvas.drawText("Medidas: ", startX + 10f, textY, labelPaint)
        val shortAction = if (item.actionTaken.length > 80) item.actionTaken.take(77) + "..." else item.actionTaken
        canvas.drawText(shortAction.ifEmpty { "Nenhuma medida registrada." }, startX + 80f, textY, bodyPaint)

        scrollYOffset += itemHeight + 10f
    }

    fun exportOccurrenceReport(
        context: Context,
        company: Company,
        collaborator: Collaborator,
        occurrence: Occurrence
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Paints
            val titlePaint = Paint().apply {
                color = Color.rgb(18, 102, 60) // Deep Safety Green
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val subtitlePaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }

            val sectionPaint = Paint().apply {
                color = Color.rgb(18, 102, 60)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val labelPaint = Paint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 51, 51)
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val borderPaint = Paint().apply {
                color = Color.rgb(200, 200, 200)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2) // 515 pts

            // --- HEADER ---
            canvas.drawText("RELATÓRIO DETALHADO DE OCORRÊNCIA", marginX, currentY, titlePaint)
            currentY += 18f
            
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            canvas.drawText("Gerado em ${sdf.format(Date())} por Priorize SST", marginX, currentY, subtitlePaint)
            currentY += 25f

            // Top Header decorative line
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 3f, Paint().apply {
                color = Color.rgb(18, 102, 60)
                style = Paint.Style.FILL
            })
            currentY += 20f

            // --- COMPANY BLOCK ---
            canvas.drawText("1. DADOS DA EMPRESA", marginX, currentY, sectionPaint)
            currentY += 15f
            
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            val contentY = currentY + 15f
            canvas.drawText("Razão Social: ", marginX + 10f, contentY, labelPaint)
            canvas.drawText(company.name, marginX + 80f, contentY, bodyPaint)
            canvas.drawText("CNPJ: ", marginX + 300f, contentY, labelPaint)
            canvas.drawText(company.cnpj, marginX + 340f, contentY, bodyPaint)
            canvas.drawText("Endereço: ", marginX + 10f, contentY + 18f, labelPaint)
            canvas.drawText(company.address, marginX + 80f, contentY + 18f, bodyPaint)
            canvas.drawText("Setor/Ramo: ", marginX + 300f, contentY + 18f, labelPaint)
            canvas.drawText(company.sector, marginX + 370f, contentY + 18f, bodyPaint)
            currentY += 65f

            // --- COLLABORATOR BLOCK ---
            canvas.drawText("2. COLABORADOR ENVOLVIDO", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            val collabContentY = currentY + 15f
            canvas.drawText("Nome: ", marginX + 10f, collabContentY, labelPaint)
            canvas.drawText(collaborator.name, marginX + 80f, collabContentY, bodyPaint)
            canvas.drawText("Matrícula: ", marginX + 300f, collabContentY, labelPaint)
            canvas.drawText(collaborator.registration.ifEmpty { "N/A" }, marginX + 360f, collabContentY, bodyPaint)
            canvas.drawText("Cargo: ", marginX + 10f, collabContentY + 18f, labelPaint)
            canvas.drawText(collaborator.role, marginX + 80f, collabContentY + 18f, bodyPaint)
            canvas.drawText("Setor: ", marginX + 300f, collabContentY + 18f, labelPaint)
            canvas.drawText(collaborator.sector.ifEmpty { "Não Definido" }, marginX + 360f, collabContentY + 18f, bodyPaint)
            currentY += 65f

            // --- OCCURRENCE DETAILS BLOCK ---
            canvas.drawText("3. DETALHES DA OCORRÊNCIA", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 120f, borderPaint)
            val occContentY = currentY + 15f
            
            canvas.drawText("Tipo de Ocorrência: ", marginX + 10f, occContentY, labelPaint)
            canvas.drawText(occurrence.type, marginX + 110f, occContentY, bodyPaint)
            canvas.drawText("Gravidade: ", marginX + 300f, occContentY, labelPaint)
            canvas.drawText(occurrence.severity, marginX + 360f, occContentY, bodyPaint)

            canvas.drawText("Data: ", marginX + 10f, occContentY + 18f, labelPaint)
            canvas.drawText(occurrence.date, marginX + 110f, occContentY + 18f, bodyPaint)
            canvas.drawText("Horário: ", marginX + 300f, occContentY + 18f, labelPaint)
            canvas.drawText(occurrence.time, marginX + 360f, occContentY + 18f, bodyPaint)

            canvas.drawText("Local/Setor: ", marginX + 10f, occContentY + 36f, labelPaint)
            canvas.drawText(occurrence.local, marginX + 110f, occContentY + 36f, bodyPaint)
            canvas.drawText("Status do Processo: ", marginX + 300f, occContentY + 36f, labelPaint)
            canvas.drawText(occurrence.status, marginX + 410f, occContentY + 36f, bodyPaint)

            canvas.drawText("Atend. Médico: ", marginX + 10f, occContentY + 54f, labelPaint)
            canvas.drawText(if (occurrence.medicalAttention) "Sim" else "Não", marginX + 110f, occContentY + 54f, bodyPaint)
            canvas.drawText("Dias de Afastamento: ", marginX + 300f, occContentY + 54f, labelPaint)
            canvas.drawText("${occurrence.daysOff} dias", marginX + 410f, occContentY + 54f, bodyPaint)

            canvas.drawText("Descrição do ocorrido:", marginX + 10f, occContentY + 75f, labelPaint)
            
            // Text wrap for description
            val descLines = wrapText(occurrence.description, 85)
            var descY = occContentY + 87f
            for (line in descLines.take(3)) {
                canvas.drawText(line, marginX + 15f, descY, bodyPaint)
                descY += 12f
            }

            currentY += 140f

            // --- CORRECTIVE MEASURES BLOCK ---
            canvas.drawText("4. MEDIDAS CORRETIVAS ADOTADAS", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 65f, borderPaint)
            val actionY = currentY + 15f
            
            val actionText = occurrence.actionTaken.ifEmpty { "Nenhuma medida de contingência ou prevenção registrada até o momento." }
            val actionLines = wrapText(actionText, 85)
            var actY = actionY + 5f
            for (line in actionLines.take(4)) {
                canvas.drawText(line, marginX + 10f, actY, bodyPaint)
                actY += 12f
            }

            // Draw a footer
            val footerY = pageHeight - 35f
            canvas.drawRect(marginX, footerY - 5f, marginX + contentWidth, footerY - 4f, Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 0.5f })
            canvas.drawText("Relatório gerado via Priorize SST em ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())} • Documento de controle interno", marginX, footerY + 10f, subtitlePaint.apply { textSize = 7.5f })

            pdfDocument.finishPage(page)

            val fileName = "Relatorio_Ocorrencia_${occurrence.occurrenceId}_${System.currentTimeMillis()}.pdf"
            val targetFile = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(targetFile)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            sharePdfFile(context, targetFile, "Compartilhar Relatório de Ocorrência")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Falha ao gerar relatório: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportAsoReport(
        context: Context,
        company: Company,
        collaborator: Collaborator,
        aso: Aso
    ) {
        try {
            val pdfDocument = android.graphics.pdf.PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Paints
            val titlePaint = Paint().apply {
                color = Color.rgb(18, 102, 60) // Deep Safety Green
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val subtitlePaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }

            val sectionPaint = Paint().apply {
                color = Color.rgb(18, 102, 60)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val labelPaint = Paint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 51, 51)
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val borderPaint = Paint().apply {
                color = Color.rgb(200, 200, 200)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2) // 515 pts

            // --- HEADER ---
            canvas.drawText("ATESTADO DE SAÚDE OCUPACIONAL - ASO", marginX, currentY, titlePaint)
            currentY += 18f
            
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
            canvas.drawText("Gerado em ${sdf.format(java.util.Date())} por Priorize SST", marginX, currentY, subtitlePaint)
            currentY += 25f

            // Top Header decorative line
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 3f, Paint().apply {
                color = Color.rgb(18, 102, 60)
                style = Paint.Style.FILL
            })
            currentY += 20f

            // --- COMPANY BLOCK ---
            canvas.drawText("1. IDENTIFICAÇÃO DO EMPREGADOR", marginX, currentY, sectionPaint)
            currentY += 15f
            
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            val contentY = currentY + 15f
            canvas.drawText("Razão Social: ", marginX + 10f, contentY, labelPaint)
            canvas.drawText(company.name, marginX + 85f, contentY, bodyPaint)
            canvas.drawText("CNPJ: ", marginX + 300f, contentY, labelPaint)
            canvas.drawText(company.cnpj, marginX + 340f, contentY, bodyPaint)
            canvas.drawText("Endereço: ", marginX + 10f, contentY + 18f, labelPaint)
            canvas.drawText(company.address, marginX + 85f, contentY + 18f, bodyPaint)
            canvas.drawText("Setor/Ramo: ", marginX + 300f, contentY + 18f, labelPaint)
            canvas.drawText(company.sector, marginX + 370f, contentY + 18f, bodyPaint)
            currentY += 65f

            // --- COLLABORATOR BLOCK ---
            canvas.drawText("2. IDENTIFICAÇÃO DO TRABALHADOR", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            val collabContentY = currentY + 15f
            canvas.drawText("Nome: ", marginX + 10f, collabContentY, labelPaint)
            canvas.drawText(collaborator.name, marginX + 85f, collabContentY, bodyPaint)
            canvas.drawText("Matrícula: ", marginX + 300f, collabContentY, labelPaint)
            canvas.drawText(collaborator.registration.ifEmpty { "N/A" }, marginX + 360f, collabContentY, bodyPaint)
            canvas.drawText("Cargo: ", marginX + 10f, collabContentY + 18f, labelPaint)
            canvas.drawText(collaborator.role, marginX + 85f, collabContentY + 18f, bodyPaint)
            canvas.drawText("Setor: ", marginX + 300f, collabContentY + 18f, labelPaint)
            canvas.drawText(collaborator.sector.ifEmpty { "Não Definido" }, marginX + 360f, collabContentY + 18f, bodyPaint)
            currentY += 65f

            // --- ASO DETAILS BLOCK ---
            canvas.drawText("3. DADOS DO EXAME MÉDICO (ASO)", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 130f, borderPaint)
            val asoContentY = currentY + 15f
            
            canvas.drawText("Tipo de ASO: ", marginX + 10f, asoContentY, labelPaint)
            canvas.drawText(aso.asoType, marginX + 110f, asoContentY, bodyPaint)
            canvas.drawText("Número do ASO: ", marginX + 300f, asoContentY, labelPaint)
            canvas.drawText(aso.asoNumber.ifEmpty { "N/A" }, marginX + 390f, asoContentY, bodyPaint)

            canvas.drawText("Data do Exame: ", marginX + 10f, asoContentY + 18f, labelPaint)
            canvas.drawText(aso.examDate, marginX + 110f, asoContentY + 18f, bodyPaint)
            canvas.drawText("Data de Validade: ", marginX + 300f, asoContentY + 18f, labelPaint)
            canvas.drawText(aso.expirationDate, marginX + 390f, asoContentY + 18f, bodyPaint)

            canvas.drawText("Médico Examinador: ", marginX + 10f, asoContentY + 36f, labelPaint)
            canvas.drawText(aso.doctorName, marginX + 110f, asoContentY + 36f, bodyPaint)
            canvas.drawText("CRM: ", marginX + 300f, asoContentY + 36f, labelPaint)
            canvas.drawText(aso.crm, marginX + 335f, asoContentY + 36f, bodyPaint)

            canvas.drawText("Clínica / Local: ", marginX + 10f, asoContentY + 54f, labelPaint)
            canvas.drawText(aso.clinicName, marginX + 110f, asoContentY + 54f, bodyPaint)

            canvas.drawText("Parecer Médico: ", marginX + 10f, asoContentY + 75f, labelPaint)
            val resultColor = when (aso.result) {
                "Apto" -> Color.rgb(18, 102, 60)
                "Apto com restrições" -> Color.rgb(200, 120, 0)
                else -> Color.RED
            }
            canvas.drawText(aso.result.uppercase(), marginX + 110f, asoContentY + 75f, Paint(bodyPaint).apply { color = resultColor; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })

            if (aso.result == "Apto com restrições") {
                canvas.drawText("Restrições descritas:", marginX + 10f, asoContentY + 92f, labelPaint)
                val restLines = wrapText(aso.restrictions.ifEmpty { "Nenhuma especificação informada." }, 85)
                var restY = asoContentY + 104f
                for (line in restLines.take(2)) {
                    canvas.drawText(line, marginX + 20f, restY, bodyPaint)
                    restY += 12f
                }
            } else {
                canvas.drawText("Observações:", marginX + 10f, asoContentY + 92f, labelPaint)
                val obsLines = wrapText(aso.observations.ifEmpty { "Sem observações adicionais." }, 85)
                var obsY = asoContentY + 104f
                for (line in obsLines.take(2)) {
                    canvas.drawText(line, marginX + 20f, obsY, bodyPaint)
                    obsY += 12f
                }
            }

            currentY += 150f

            // --- SIGNATURES BLOCK ---
            canvas.drawText("4. ASSINATURAS", marginX, currentY, sectionPaint)
            currentY += 15f

            val signBoxY = currentY
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 110f, borderPaint)

            val lineWidth = 180f
            val leftLineX = marginX + 30f
            val rightLineX = marginX + contentWidth - 30f - lineWidth

            val signatureLineY = signBoxY + 70f
            canvas.drawLine(leftLineX, signatureLineY, leftLineX + lineWidth, signatureLineY, bodyPaint)
            canvas.drawLine(rightLineX, signatureLineY, rightLineX + lineWidth, signatureLineY, bodyPaint)

            canvas.drawText("Assinatura do Trabalhador", leftLineX + 25f, signatureLineY + 15f, labelPaint)
            canvas.drawText(collaborator.name, leftLineX + 10f, signatureLineY + 30f, bodyPaint)

            canvas.drawText("Assinatura do Médico", rightLineX + 35f, signatureLineY + 15f, labelPaint)
            canvas.drawText(aso.doctorName, rightLineX + 10f, signatureLineY + 30f, bodyPaint)
            canvas.drawText("CRM ${aso.crm}", rightLineX + 10f, signatureLineY + 42f, subtitlePaint)

            // Draw a footer
            val footerY = pageHeight - 35f
            canvas.drawRect(marginX, footerY - 5f, marginX + contentWidth, footerY - 4f, Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 0.5f })
            canvas.drawText("Atestado de Saúde Ocupacional emitido e controlado via Priorize SST", marginX, footerY + 10f, subtitlePaint.apply { textSize = 7.5f })

            pdfDocument.finishPage(page)

            val fileName = "ASO_${collaborator.name.replace(" ", "_")}_${aso.asoType}_${System.currentTimeMillis()}.pdf"
            val targetFile = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(targetFile)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            sharePdfFile(context, targetFile, "Compartilhar ASO")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Falha ao gerar ASO PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportInspectionReport(
        context: Context,
        company: Company,
        inspection: Inspection
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.rgb(18, 102, 60)
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val subtitlePaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }

            val sectionPaint = Paint().apply {
                color = Color.rgb(18, 102, 60)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val labelPaint = Paint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 51, 51)
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val borderPaint = Paint().apply {
                color = Color.rgb(200, 200, 200)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2)

            canvas.drawText("RELATÓRIO DE INSPEÇÃO DE SST", marginX, currentY, titlePaint)
            currentY += 18f

            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            canvas.drawText("Gerado em ${sdf.format(Date())} por Priorize SST", marginX, currentY, subtitlePaint)
            currentY += 25f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 3f, Paint().apply {
                color = Color.rgb(18, 102, 60)
                style = Paint.Style.FILL
            })
            currentY += 20f

            // COMPANY BLOCK
            canvas.drawText("1. DADOS DA EMPRESA", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            val contentY = currentY + 15f
            canvas.drawText("Razão Social: ", marginX + 10f, contentY, labelPaint)
            canvas.drawText(company.name, marginX + 80f, contentY, bodyPaint)
            canvas.drawText("CNPJ: ", marginX + 300f, contentY, labelPaint)
            canvas.drawText(company.cnpj, marginX + 340f, contentY, bodyPaint)
            canvas.drawText("Endereço: ", marginX + 10f, contentY + 18f, labelPaint)
            canvas.drawText(company.address, marginX + 80f, contentY + 18f, bodyPaint)
            canvas.drawText("Setor/Ramo: ", marginX + 300f, contentY + 18f, labelPaint)
            canvas.drawText(company.sector, marginX + 370f, contentY + 18f, bodyPaint)
            currentY += 65f

            // INSPECTION DETAILS BLOCK
            canvas.drawText("2. DADOS DA INSPEÇÃO", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 110f, borderPaint)
            val inspY = currentY + 15f

            canvas.drawText("Título: ", marginX + 10f, inspY, labelPaint)
            canvas.drawText(inspection.title, marginX + 80f, inspY, bodyPaint)

            canvas.drawText("Data: ", marginX + 300f, inspY, labelPaint)
            canvas.drawText(inspection.date, marginX + 340f, inspY, bodyPaint)

            canvas.drawText("Inspetor: ", marginX + 10f, inspY + 18f, labelPaint)
            canvas.drawText(inspection.inspectorName, marginX + 80f, inspY + 18f, bodyPaint)

            canvas.drawText("Setor/Local: ", marginX + 300f, inspY + 18f, labelPaint)
            canvas.drawText(inspection.sector, marginX + 370f, inspY + 18f, bodyPaint)

            canvas.drawText("Tipo: ", marginX + 10f, inspY + 36f, labelPaint)
            canvas.drawText(inspection.type, marginX + 80f, inspY + 36f, bodyPaint)

            canvas.drawText("Status: ", marginX + 300f, inspY + 36f, labelPaint)
            canvas.drawText(inspection.status, marginX + 350f, inspY + 36f, bodyPaint)

            canvas.drawText("Resultado Geral: ", marginX + 10f, inspY + 54f, labelPaint)
            canvas.drawText(inspection.result, marginX + 110f, inspY + 54f, labelPaint.apply {
                color = when(inspection.result) {
                    "Conforme" -> Color.rgb(18, 102, 60)
                    "Não Conforme" -> Color.RED
                    else -> Color.rgb(200, 120, 0)
                }
            })

            currentY += 130f

            // FINDINGS & ACTION PLAN
            canvas.drawText("3. APONTAMENTOS / CONSTATAÇÕES", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 80f, borderPaint)
            val findY = currentY + 15f
            val findText = inspection.findings.ifEmpty { "Nenhum apontamento específico registrado." }
            val findLines = wrapText(findText, 85)
            var fLineY = findY
            for (line in findLines.take(5)) {
                canvas.drawText(line, marginX + 10f, fLineY, bodyPaint)
                fLineY += 12f
            }
            currentY += 95f

            canvas.drawText("4. PLANO DE AÇÃO / RECOMENDAÇÕES", marginX, currentY, sectionPaint)
            currentY += 15f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 80f, borderPaint)
            val actY = currentY + 15f
            val actText = inspection.actionPlan.ifEmpty { "Nenhuma ação recomendada até o momento." }
            val actLines = wrapText(actText, 85)
            var aLineY = actY
            for (line in actLines.take(5)) {
                canvas.drawText(line, marginX + 10f, aLineY, bodyPaint)
                aLineY += 12f
            }

            // Footer
            val footerY = pageHeight - 35f
            canvas.drawRect(marginX, footerY - 5f, marginX + contentWidth, footerY - 4f, Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 0.5f })
            canvas.drawText("Relatório de Inspeção de SST gerado via Priorize SST em ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}", marginX, footerY + 10f, subtitlePaint.apply { textSize = 7.5f })

            pdfDocument.finishPage(page)

            val fileName = "Relatorio_Inspecao_${inspection.inspectionId}_${System.currentTimeMillis()}.pdf"
            val targetFile = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(targetFile)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            sharePdfFile(context, targetFile, "Compartilhar Relatório de Inspeção")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Falha ao gerar relatório de inspeção: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportTimelineReport(
        context: Context,
        company: Company,
        collaborator: Collaborator,
        events: List<Triple<String, String, String>> // (Category/Title, Date, Subtitle/Details)
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.rgb(18, 102, 60)
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val subtitlePaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }

            val labelPaint = Paint().apply {
                color = Color.BLACK
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 51, 51)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }

            val borderPaint = Paint().apply {
                color = Color.rgb(200, 200, 200)
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2)

            canvas.drawText("LINHA DO TEMPO DE SST - HISTÓRICO COMPLETO", marginX, currentY, titlePaint)
            currentY += 18f

            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            canvas.drawText("Empresa: ${company.name} • Gerado em ${sdf.format(Date())}", marginX, currentY, subtitlePaint)
            currentY += 25f

            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 3f, Paint().apply {
                color = Color.rgb(18, 102, 60)
                style = Paint.Style.FILL
            })
            currentY += 20f

            // COLLABORATOR HEADER
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 45f, borderPaint)
            val cY = currentY + 15f
            canvas.drawText("Colaborador: ", marginX + 10f, cY, labelPaint)
            canvas.drawText(collaborator.name, marginX + 80f, cY, bodyPaint)
            canvas.drawText("CPF: ", marginX + 300f, cY, labelPaint)
            canvas.drawText(collaborator.cpf, marginX + 330f, cY, bodyPaint)
            canvas.drawText("Cargo: ", marginX + 10f, cY + 18f, labelPaint)
            canvas.drawText(collaborator.role, marginX + 80f, cY + 18f, bodyPaint)
            canvas.drawText("Admissão: ", marginX + 300f, cY + 18f, labelPaint)
            canvas.drawText(collaborator.admissionDate, marginX + 360f, cY + 18f, bodyPaint)
            currentY += 60f

            canvas.drawText("HISTÓRICO CRONOLÓGICO DE EVENTOS (MAIS RECENTE AO MAIS ANTIGO)", marginX, currentY, labelPaint)
            currentY += 15f

            for (ev in events) {
                if (currentY > pageHeight - 80f) break
                canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 40f, borderPaint)
                canvas.drawText(ev.second, marginX + 10f, currentY + 16f, labelPaint.apply { color = Color.rgb(18, 102, 60) })
                canvas.drawText(ev.first, marginX + 90f, currentY + 16f, labelPaint.apply { color = Color.BLACK })
                canvas.drawText(ev.third, marginX + 10f, currentY + 30f, bodyPaint)
                currentY += 48f
            }

            val footerY = pageHeight - 35f
            canvas.drawRect(marginX, footerY - 5f, marginX + contentWidth, footerY - 4f, Paint().apply { color = Color.rgb(220, 220, 220); strokeWidth = 0.5f })
            canvas.drawText("Relatório da Linha do Tempo gerado via Priorize SST em ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}", marginX, footerY + 10f, subtitlePaint.apply { textSize = 7.5f })

            pdfDocument.finishPage(page)

            val fileName = "Linha_do_Tempo_${collaborator.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
            val targetFile = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(targetFile)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            pdfDocument.close()

            sharePdfFile(context, targetFile, "Compartilhar Linha do Tempo")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Falha ao gerar Linha do Tempo PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportDashboardExecutiveReport(
        context: Context,
        company: Company,
        collaborators: List<Collaborator>,
        occurrences: List<Occurrence>,
        asos: List<Aso>,
        epis: List<Epi>,
        epiDeliveries: List<EpiDelivery>,
        inspections: List<Inspection>,
        actionPlans: List<com.example.data.ActionPlan>,
        complianceScore: Int
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val brandColor = Color.rgb(18, 158, 145) // SST Brand Teal
            val darkTextColor = Color.rgb(15, 23, 42)
            val lightTextColor = Color.rgb(100, 116, 139)

            // Header Background Banner
            val headerBgPaint = Paint().apply {
                color = brandColor
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, headerBgPaint)

            // White Header Title
            val headerTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("RELATÓRIO EXECUTIVO DE SEGURANÇA E SAÚDE NO TRABALHO (SST)", 20f, 40f, headerTitlePaint)

            val headerSubPaint = Paint().apply {
                color = Color.rgb(220, 252, 231)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }
            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText("Empresa: ${company.name} | CNPJ: ${company.cnpj.ifBlank { "Não informado" }}", 20f, 65f, headerSubPaint)
            canvas.drawText("Data do Relatório: $dateStr | Score de Conformidade SST: $complianceScore%", 20f, 85f, headerSubPaint)

            var y = 140f

            val sectionTitlePaint = Paint().apply {
                color = brandColor
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = darkTextColor
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }
            val boldPaint = Paint().apply {
                color = darkTextColor
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }

            // 1. Resumo do Diagnóstico Executive Score
            canvas.drawText("1. DIAGNÓSTICO GERAL E INDICADORES CHAVE (KPIs)", 20f, y, sectionTitlePaint)
            y += 8f
            canvas.drawLine(20f, y, pageWidth - 20f, y, linePaint)
            y += 20f

            val totalCollab = collaborators.size
            val activeOcc = occurrences.count { it.status == "Em análise" }
            val totalDaysOff = occurrences.sumOf { it.daysOff }
            val validAsos = asos.count { it.result != "Inapto" }
            val pendingActionPlans = actionPlans.count { it.status != "Concluído" }
            val totalInspections = inspections.size

            canvas.drawText("• Total de Colaboradores Ativos: $totalCollab", 30f, y, bodyPaint)
            canvas.drawText("• Score Global de Conformidade: $complianceScore%", 300f, y, boldPaint)
            y += 18f
            canvas.drawText("• Ocorrências em Aberto/Análise: $activeOcc", 30f, y, bodyPaint)
            canvas.drawText("• Total de Dias de Afastamento: $totalDaysOff dias", 300f, y, bodyPaint)
            y += 18f
            canvas.drawText("• Exames ASO Válidos: $validAsos / ${asos.size}", 30f, y, bodyPaint)
            canvas.drawText("• Planos de Ação Pendentes: $pendingActionPlans / ${actionPlans.size}", 300f, y, bodyPaint)
            y += 18f
            canvas.drawText("• Inspeções Registradas: $totalInspections", 30f, y, bodyPaint)
            canvas.drawText("• Equipamentos EPI Cadastrados: ${epis.size}", 300f, y, bodyPaint)
            y += 30f

            // 2. Detalhes de Acidentes & Ocorrências
            canvas.drawText("2. REGISTRO DE OCORRÊNCIAS E ACIDENTES DE TRABALHO", 20f, y, sectionTitlePaint)
            y += 8f
            canvas.drawLine(20f, y, pageWidth - 20f, y, linePaint)
            y += 20f

            if (occurrences.isEmpty()) {
                canvas.drawText("Nenhuma ocorrência registrada para esta empresa.", 30f, y, bodyPaint)
                y += 20f
            } else {
                canvas.drawText("Tipo", 30f, y, boldPaint)
                canvas.drawText("Setor / Descrição", 140f, y, boldPaint)
                canvas.drawText("Gravidade", 360f, y, boldPaint)
                canvas.drawText("Status", 480f, y, boldPaint)
                y += 12f

                occurrences.take(8).forEach { occ ->
                    canvas.drawText(occ.type.take(15), 30f, y, bodyPaint)
                    canvas.drawText(occ.description.take(32), 140f, y, bodyPaint)
                    canvas.drawText(occ.severity, 360f, y, bodyPaint)
                    canvas.drawText(occ.status, 480f, y, bodyPaint)
                    y += 16f
                }
                y += 10f
            }

            // 3. Planos de Ação e Recomendações Prioritárias
            canvas.drawText("3. PLANOS DE AÇÃO E PREVENÇÃO DE RISCOS", 20f, y, sectionTitlePaint)
            y += 8f
            canvas.drawLine(20f, y, pageWidth - 20f, y, linePaint)
            y += 20f

            if (actionPlans.isEmpty()) {
                canvas.drawText("Nenhum plano de ação registrado no momento.", 30f, y, bodyPaint)
                y += 20f
            } else {
                canvas.drawText("Título do Plano", 30f, y, boldPaint)
                canvas.drawText("Responsável", 220f, y, boldPaint)
                canvas.drawText("Prioridade", 380f, y, boldPaint)
                canvas.drawText("Status", 480f, y, boldPaint)
                y += 12f

                actionPlans.take(6).forEach { plan ->
                    canvas.drawText(plan.title.take(25), 30f, y, bodyPaint)
                    canvas.drawText(plan.responsibleName.take(20), 220f, y, bodyPaint)
                    canvas.drawText(plan.priority, 380f, y, bodyPaint)
                    canvas.drawText(plan.status, 480f, y, bodyPaint)
                    y += 16f
                }
                y += 10f
            }

            // Footer
            val footerPaint = Paint().apply {
                color = lightTextColor
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                isAntiAlias = true
            }
            canvas.drawText("Relatório gerado automaticamente pelo Sistema SST Pro - Gestão Integrada de Segurança no Trabalho.", 20f, pageHeight - 30f, footerPaint)

            pdfDocument.finishPage(page)

            val fileName = "Relatorio_Executivo_SST_${company.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
            val targetFile: File

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    val os: OutputStream? = context.contentResolver.openOutputStream(uri)
                    if (os != null) {
                        pdfDocument.writeTo(os)
                        os.close()
                    }
                }
                targetFile = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                targetFile = File(downloadsDir, fileName)
                val os = FileOutputStream(targetFile)
                pdfDocument.writeTo(os)
                os.close()
            }

            pdfDocument.close()
            sharePdfFile(context, targetFile, "Compartilhar Relatório Executivo SST")
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Falha ao gerar Relatório Executivo PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun wrapText(text: String, limit: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            if (currentLine.length + word.length + 1 > limit) {
                lines.add(currentLine.toString())
                currentLine = StringBuilder(word)
            } else {
                if (currentLine.isNotEmpty()) {
                    currentLine.append(" ")
                }
                currentLine.append(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines
    }

    // Auxiliary relative tracking offset since we draw in standard loop
    private var scrollYOffset = 0f
    
    // Set active drawing helper coordinate
    fun initYCoord(y: Float) {
        scrollYOffset = y
    }
    
    fun getNextYCoord(): Float {
        return scrollYOffset
    }

    private fun sharePdfFile(context: Context, file: File, title: String) {
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = android.content.Intent.createChooser(intent, title).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Erro ao compartilhar PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
