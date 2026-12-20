package com.example.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.BarkhadleSeedData
import com.example.data.Student
import com.example.data.Teacher
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a real Microsoft Excel (.xlsx / OOXML) workbook:
 * BARKHADLE_PRIMARY_SCHOOL_DATABASE.xlsx
 * Worksheets:
 *   1. Ardayda 100      (Excel Table + AutoFilter + Freeze Top Row + Text Phone Numbers)
 *   2. Macallimiinta 20 (Excel Table + AutoFilter + Freeze Top Row + Text Phone Numbers)
 *   3. Warbixin         (Live Excel Formulas: COUNTA, COUNTIF, SUM + Dark Green/White/Gold theme)
 */
object ExcelXlsxExporter {

    const val WORKBOOK_FILE_NAME = "BARKHADLE_PRIMARY_SCHOOL_DATABASE.xlsx"

    fun generateWorkbookFile(
        context: Context,
        students: List<Student>,
        teachers: List<Teacher>,
    ): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(outDir, WORKBOOK_FILE_NAME)
        val sortedStudents = students.sortedBy { it.studentId }
        val sortedTeachers = teachers.sortedBy { it.teacherId }
        FileOutputStream(file).use { fos ->
            writeWorkbookZip(fos, sortedStudents, sortedTeachers)
        }
        return file
    }

    fun shareWorkbook(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Barkhadle Primary School Excel Database")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $WORKBOOK_FILE_NAME"))
    }

    private fun writeWorkbookZip(
        outputStream: FileOutputStream,
        students: List<Student>,
        teachers: List<Teacher>,
    ) {
        val lastStudentRow = maxOf(2, students.size + 1)
        val lastTeacherRow = maxOf(2, teachers.size + 1)

        ZipOutputStream(outputStream).use { zip ->
            zip.putXml("[Content_Types].xml", contentTypesXml())
            zip.putXml("_rels/.rels", rootRelsXml())
            zip.putXml("xl/workbook.xml", workbookXml())
            zip.putXml("xl/_rels/workbook.xml.rels", workbookRelsXml())
            zip.putXml("xl/styles.xml", stylesXml())
            zip.putXml("xl/worksheets/sheet1.xml", studentsSheetXml(students, lastStudentRow))
            zip.putXml("xl/worksheets/_rels/sheet1.xml.rels", sheetTableRelXml("table1.xml"))
            zip.putXml("xl/tables/table1.xml", studentsTableXml(lastStudentRow))
            zip.putXml("xl/worksheets/sheet2.xml", teachersSheetXml(teachers, lastTeacherRow))
            zip.putXml("xl/worksheets/_rels/sheet2.xml.rels", sheetTableRelXml("table2.xml"))
            zip.putXml("xl/tables/table2.xml", teachersTableXml(lastTeacherRow))
            zip.putXml("xl/worksheets/sheet3.xml", reportSheetXml(lastStudentRow, lastTeacherRow))
        }
    }

    private fun ZipOutputStream.putXml(path: String, xml: String) {
        putNextEntry(ZipEntry(path))
        write(xml.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/tables/table1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.table+xml"/>
  <Override PartName="/xl/tables/table2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.table+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Ardayda 100" sheetId="1" r:id="rId1"/>
    <sheet name="Macallimiinta 20" sheetId="2" r:id="rId2"/>
    <sheet name="Warbixin" sheetId="3" r:id="rId3"/>
  </sheets>
  <calcPr fullCalcOnLoad="1"/>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun sheetTableRelXml(tableName: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/table" Target="../tables/$tableName"/>
</Relationships>"""

    /**
     * Style indices (cellXfs):
     * 0: Default white cell
     * 1: Header (Dark Green #0B4D36 fill, Bold White text, Gold bottom border)
     * 2: Zebra white row text
     * 3: Zebra soft gold tint (#FBF6E3) row text
     * 4: Phone text format (@) white
     * 5: Phone text format (@) soft gold tint
     * 6: Report Title Banner (Dark Green #0B4D36, Bold White 16pt)
     * 7: Report Section Header (Light Gold #F5E6A8, Bold Dark Green #0B4D36)
     * 8: Report Metric Label (White, Bold Dark Green)
     * 9: Report Metric Value Formula (Light Gold tint #FDF9EC, Bold Dark Green integer)
     * 10: Report Total Row Label (Dark Green #0B4D36, Bold White)
     * 11: Report Total Row Value (Dark Green #0B4D36, Bold Gold #F5E6A8 integer)
     */
    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="@"/>
  </numFmts>
  <fonts count="6">
    <font><sz val="11"/><color rgb="FF1A202C"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="16"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="12"/><color rgb="FF0B4D36"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF0B4D36"/><name val="Calibri"/></font>
    <font><b/><sz val="12"/><color rgb="FFF5E6A8"/><name val="Calibri"/></font>
  </fonts>
  <fills count="6">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0B4D36"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFBF6E3"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF5E6A8"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD6DFDA"/></left>
      <right style="thin"><color rgb="FFD6DFDA"/></right>
      <top style="thin"><color rgb="FFD6DFDA"/></top>
      <bottom style="thin"><color rgb="FFD6DFDA"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="thin"><color rgb="FF0B4D36"/></left>
      <right style="thin"><color rgb="FF0B4D36"/></right>
      <top style="thin"><color rgb="FF0B4D36"/></top>
      <bottom style="medium"><color rgb="FFD4AF37"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellXfs count="12">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="2" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="5" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="5" borderId="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="3" borderId="1" applyNumberFormat="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="2" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="1" fontId="4" fillId="3" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="2" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="1" fontId="5" fillId="2" borderId="2" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun studentsSheetXml(students: List<Student>, lastRow: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheetViews><sheetView tabSelected="1" workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("""<cols><col min="1" max="1" width="16" customWidth="1"/><col min="2" max="2" width="32" customWidth="1"/><col min="3" max="3" width="13" customWidth="1"/><col min="4" max="4" width="14" customWidth="1"/><col min="5" max="5" width="22" customWidth="1"/></cols>""")
        append("""<sheetData>""")
        append("""<row r="1" ht="26" customHeight="1">""")
        listOf("A1" to "Student ID", "B1" to "Student Name", "C1" to "Gender", "D1" to "Grade", "E1" to "Parent Phone Number").forEach { (ref, text) ->
            append("""<c r="$ref" s="1" t="inlineStr"><is><t>${esc(text)}</t></is></c>""")
        }
        append("""</row>""")
        students.forEachIndexed { idx, s ->
            val r = idx + 2
            val txtStyle = if (idx % 2 == 0) 2 else 3
            val phStyle = if (idx % 2 == 0) 4 else 5
            append("""<row r="$r" ht="20" customHeight="1">""")
            append("""<c r="A$r" s="$txtStyle" t="inlineStr"><is><t>${esc(s.studentId)}</t></is></c>""")
            append("""<c r="B$r" s="$txtStyle" t="inlineStr"><is><t>${esc(s.fullName)}</t></is></c>""")
            append("""<c r="C$r" s="$txtStyle" t="inlineStr"><is><t>${esc(s.gender)}</t></is></c>""")
            append("""<c r="D$r" s="$txtStyle" t="inlineStr"><is><t>${esc(s.className)}</t></is></c>""")
            append("""<c r="E$r" s="$phStyle" t="inlineStr"><is><t>${esc(s.parentPhone)}</t></is></c>""")
            append("""</row>""")
        }
        append("""</sheetData>""")
        append("""<autoFilter ref="A1:E$lastRow"/>""")
        append("""<tableParts count="1"><tablePart r:id="rId1"/></tableParts>""")
        append("""</worksheet>""")
    }

    private fun studentsTableXml(lastRow: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<table xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" id="1" name="ArdaydaTable" displayName="ArdaydaTable" ref="A1:E$lastRow" totalsRowShown="0">
  <autoFilter ref="A1:E$lastRow"/>
  <tableColumns count="5">
    <tableColumn id="1" name="Student ID"/>
    <tableColumn id="2" name="Student Name"/>
    <tableColumn id="3" name="Gender"/>
    <tableColumn id="4" name="Grade"/>
    <tableColumn id="5" name="Parent Phone Number"/>
  </tableColumns>
  <tableStyleInfo name="TableStyleMedium4" showFirstColumn="0" showLastColumn="0" showRowStripes="1" showColumnStripes="0"/>
</table>"""

    private fun teachersSheetXml(teachers: List<Teacher>, lastRow: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("""<cols><col min="1" max="1" width="16" customWidth="1"/><col min="2" max="2" width="32" customWidth="1"/><col min="3" max="3" width="22" customWidth="1"/><col min="4" max="4" width="24" customWidth="1"/></cols>""")
        append("""<sheetData>""")
        append("""<row r="1" ht="26" customHeight="1">""")
        listOf("A1" to "Teacher ID", "B1" to "Teacher Name", "C1" to "Subject", "D1" to "Teacher Phone Number").forEach { (ref, text) ->
            append("""<c r="$ref" s="1" t="inlineStr"><is><t>${esc(text)}</t></is></c>""")
        }
        append("""</row>""")
        teachers.forEachIndexed { idx, t ->
            val r = idx + 2
            val txtStyle = if (idx % 2 == 0) 2 else 3
            val phStyle = if (idx % 2 == 0) 4 else 5
            append("""<row r="$r" ht="20" customHeight="1">""")
            append("""<c r="A$r" s="$txtStyle" t="inlineStr"><is><t>${esc(t.teacherId)}</t></is></c>""")
            append("""<c r="B$r" s="$txtStyle" t="inlineStr"><is><t>${esc(t.fullName)}</t></is></c>""")
            append("""<c r="C$r" s="$txtStyle" t="inlineStr"><is><t>${esc(t.subject)}</t></is></c>""")
            append("""<c r="D$r" s="$phStyle" t="inlineStr"><is><t>${esc(t.phone)}</t></is></c>""")
            append("""</row>""")
        }
        append("""</sheetData>""")
        append("""<autoFilter ref="A1:D$lastRow"/>""")
        append("""<tableParts count="1"><tablePart r:id="rId1"/></tableParts>""")
        append("""</worksheet>""")
    }

    private fun teachersTableXml(lastRow: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<table xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" id="2" name="MacallimiintaTable" displayName="MacallimiintaTable" ref="A1:D$lastRow" totalsRowShown="0">
  <autoFilter ref="A1:D$lastRow"/>
  <tableColumns count="4">
    <tableColumn id="1" name="Teacher ID"/>
    <tableColumn id="2" name="Teacher Name"/>
    <tableColumn id="3" name="Subject"/>
    <tableColumn id="4" name="Teacher Phone Number"/>
  </tableColumns>
  <tableStyleInfo name="TableStyleMedium4" showFirstColumn="0" showLastColumn="0" showRowStripes="1" showColumnStripes="0"/>
</table>"""

    private fun reportSheetXml(lastStudentRow: Int, lastTeacherRow: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("""<cols><col min="1" max="1" width="32" customWidth="1"/><col min="2" max="2" width="18" customWidth="1"/><col min="3" max="3" width="6" customWidth="1"/><col min="4" max="4" width="30" customWidth="1"/><col min="5" max="5" width="18" customWidth="1"/></cols>""")
        append("""<sheetData>""")
        // Title Banner
        append("""<row r="1" ht="36" customHeight="1">""")
        append("""<c r="A1" s="6" t="inlineStr"><is><t>BARKHADLE PRIMARY SCHOOL — SCHOOL REPORT (WARBIXIN)</t></is></c>""")
        for (c in listOf("B1", "C1", "D1", "E1")) append("""<c r="$c" s="6"/>""")
        append("""</row>""")
        // Section headers
        append("""<row r="3" ht="24" customHeight="1">""")
        append("""<c r="A3" s="7" t="inlineStr"><is><t>KEY SUMMARY METRIC</t></is></c><c r="B3" s="7" t="inlineStr"><is><t>TOTAL</t></is></c>""")
        append("""<c r="D3" s="7" t="inlineStr"><is><t>TEACHERS BY SUBJECT</t></is></c><c r="E3" s="7" t="inlineStr"><is><t>COUNT</t></is></c>""")
        append("""</row>""")

        val summaryRows = listOf(
            "Total Students" to "COUNTA('Ardayda 100'!A2:A$lastStudentRow)",
            "Total Male Students" to "COUNTIF('Ardayda 100'!C2:C$lastStudentRow,\"Male\")",
            "Total Female Students" to "COUNTIF('Ardayda 100'!C2:C$lastStudentRow,\"Female\")",
            "Total Teachers" to "COUNTA('Macallimiinta 20'!A2:A$lastTeacherRow)",
        )
        val subjects = BarkhadleSeedData.SUBJECTS
        for (i in 0 until maxOf(summaryRows.size, subjects.size)) {
            val r = 4 + i
            append("""<row r="$r" ht="22" customHeight="1">""")
            if (i < summaryRows.size) {
                val (label, formula) = summaryRows[i]
                append("""<c r="A$r" s="8" t="inlineStr"><is><t>${esc(label)}</t></is></c><c r="B$r" s="9"><f>$formula</f></c>""")
            }
            if (i < subjects.size) {
                val subj = subjects[i]
                append("""<c r="D$r" s="8" t="inlineStr"><is><t>${esc(subj)}</t></is></c><c r="E$r" s="9"><f>COUNTIF('Macallimiinta 20'!C2:C$lastTeacherRow,"${esc(subj)}")</f></c>""")
            }
            append("""</row>""")
        }
        // Total Teachers by Subject row
        append("""<row r="10" ht="24" customHeight="1">""")
        append("""<c r="D10" s="10" t="inlineStr"><is><t>TOTAL TEACHERS</t></is></c><c r="E10" s="11"><f>SUM(E4:E9)</f></c>""")
        append("""</row>""")

        // Students by Grade section
        append("""<row r="11" ht="24" customHeight="1">""")
        append("""<c r="A11" s="7" t="inlineStr"><is><t>STUDENTS BY GRADE</t></is></c><c r="B11" s="7" t="inlineStr"><is><t>COUNT</t></is></c>""")
        append("""</row>""")
        BarkhadleSeedData.GRADES.forEachIndexed { idx, grade ->
            val r = 12 + idx
            append("""<row r="$r" ht="21" customHeight="1">""")
            append("""<c r="A$r" s="8" t="inlineStr"><is><t>${esc(grade)}</t></is></c><c r="B$r" s="9"><f>COUNTIF('Ardayda 100'!D2:D$lastStudentRow,"${esc(grade)}")</f></c>""")
            append("""</row>""")
        }
        append("""<row r="20" ht="24" customHeight="1">""")
        append("""<c r="A20" s="10" t="inlineStr"><is><t>TOTAL STUDENTS</t></is></c><c r="B20" s="11"><f>SUM(B12:B19)</f></c>""")
        append("""</row>""")

        append("""</sheetData>""")
        append("""<mergeCells count="1"><mergeCell ref="A1:E1"/></mergeCells>""")
        append("""</worksheet>""")
    }
}
