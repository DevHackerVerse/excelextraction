package com.example.exelextraction

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.exelextraction.databinding.ActivityMainBinding
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Data class to hold subject information
    data class SubjectData(
        val name: String,
        val ut1: String,
        val ut2: String,
        val pblMark: String,
        val ue: String,
        val ia: String,
        val tw: String,
        val pr: String,
        val or: String,
        val theoryAttendance: String,
        val practicalAttendance: String
    )


    // File picker launcher
    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                readCSVFile(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val title:String;

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnAddMarks.setOnClickListener {
            // Add validation and save logic here
            saveMarksData()
        }

        // Long click on the header to load CSV file
        binding.tvHeader.setOnLongClickListener {
            openFilePicker()
            true
        }

        // Optional: Add a menu item or button to load CSV
        // You can also add a floating action button for file picking
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "text/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        filePickerLauncher.launch(Intent.createChooser(intent, "Select CSV File"))
    }

    private fun readCSVFile(uri: Uri) {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val reader = BufferedReader(InputStreamReader(inputStream))
            val lines = reader.readLines()
            reader.close()

            if (lines.isNotEmpty()) {
                parseCSVData(lines)
                Toast.makeText(this, "CSV data loaded successfully!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "CSV file is empty", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error reading CSV file: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun parseCSVData(lines: List<String>) {
        try {
            // First line contains semester title
            if (lines.isNotEmpty()) {
                val firstLine = lines[0].trim()

                // Handle different formats:
                // 1. If entire first row is semester title
                // 2. If first column contains semester title
                // 3. Remove trailing commas if any

                val semesterTitle = if (firstLine.contains(",")) {
                    // If comma-separated, take first non-empty part or combine relevant parts
                    val parts = firstLine.split(",")
                    val nonEmptyParts = parts.filter { it.trim().isNotEmpty() }

                    if (nonEmptyParts.isNotEmpty()) {
                        // Take first non-empty part, or combine first few if they seem related
                        if (nonEmptyParts.size == 1) {
                            nonEmptyParts[0].trim()
                        } else {
                            // Check if first part looks like a semester title
                            val firstPart = nonEmptyParts[0].trim()
                            if (firstPart.contains("SEMESTER", ignoreCase = true) ||
                                firstPart.contains("SEM", ignoreCase = true) ||
                                firstPart.contains("B.TECH", ignoreCase = true) ||
                                firstPart.length > 10) {
                                firstPart
                            } else {
                                // Combine first two parts if first part seems incomplete
                                "${nonEmptyParts[0].trim()} ${nonEmptyParts.getOrNull(1)?.trim() ?: ""}"
                            }
                        }
                    } else {
                        "Semester Title" // Default if all empty
                    }
                } else {
                    // No commas, entire line is semester title
                    firstLine
                }

                binding.etSemesterTitle.setText(semesterTitle)

                // Debug log to see what was extracted
                println("Extracted Semester Title: '$semesterTitle'")
                title = semesterTitle;
                println("From line: '$firstLine'")
            }

            // Skip header line (line 1) and start from line 2
            val dataStartIndex = if (lines.size > 1) {
                val secondLine = lines[1].trim()
                // Check if second line looks like headers
                if (secondLine.contains("Subject", ignoreCase = true) ||
                    secondLine.contains("UT", ignoreCase = true) ||
                    secondLine.contains("Mark", ignoreCase = true)) {
                    2 // Skip semester title and header
                } else {
                    1 // Only skip semester title
                }
            } else {
                1
            }

            val subjectLines = lines.drop(dataStartIndex)
            val subjects = mutableListOf<SubjectData>()

            for (line in subjectLines) {
                if (line.trim().isNotEmpty()) {
                    val columns = line.split(",").map { it.trim() }
                    if (columns.size >= 11) {
                        val subject = SubjectData(
                            name = columns[0],
                            ut1 = columns[1],
                            ut2 = columns[2],
                            pblMark = columns[3],
                            ue = columns[4],
                            ia = columns[5],
                            tw = columns[6],
                            pr = columns[7],
                            or = columns[8],
                            theoryAttendance = columns[9],
                            practicalAttendance = columns[10]
                        )
                        subjects.add(subject)
                    }
                }
            }

            // Populate form fields with parsed data
            populateFormFields(subjects)

        } catch (e: Exception) {
            Toast.makeText(this, "Error parsing CSV data: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun populateFormFields(subjects: List<SubjectData>) {
        // Clear all fields first
        clearAllFields()

        // Subject 1
        if (subjects.size > 0) {
            populateSubjectFields(subjects[0], 1)
        }

        // Subject 2
        if (subjects.size > 1) {
            populateSubjectFields(subjects[1], 2)
        }

        // Subject 3
        if (subjects.size > 2) {
            populateSubjectFields(subjects[2], 3)
        }

        // Subject 4
        if (subjects.size > 3) {
            populateSubjectFields(subjects[3], 4)
        }

        // Subject 5
        if (subjects.size > 4) {
            populateSubjectFields(subjects[4], 5)
        }

        // Subject 6
        if (subjects.size > 5) {
            populateSubjectFields(subjects[5], 6)
        }
    }

    private fun populateSubjectFields(subject: SubjectData, subjectNumber: Int) {
        when (subjectNumber) {
            1 -> {
                binding.etFirstSubjectName.setText(subject.name)
                binding.etFirstSubjectUT1Mark.setText(if (subject.ut1 == "0") "" else subject.ut1)
                binding.etFirstSubjectUT2Mark.setText(if (subject.ut2 == "0") "" else subject.ut2)
                binding.etFirstSubjectPBLMark.setText(if (subject.pblMark == "0") "" else subject.pblMark)
                binding.etFirstSubjectUniExamTheory.setText(if (subject.ue == "0") "" else subject.ue)
                binding.etFirstSubjectUniExamIA.setText(if (subject.ia == "0") "" else subject.ia)
                binding.etFirstSubjectUniExamTW.setText(if (subject.tw == "0") "" else subject.tw)
                binding.etFirstSubjectUniExamPR.setText(if (subject.pr == "0") "" else subject.pr)
                binding.etFirstSubjectUniExamOR.setText(if (subject.or == "0") "" else subject.or)
                binding.etFirstSubjectTheoryAttendance.setText(if (subject.theoryAttendance == "0") "" else subject.theoryAttendance)
                binding.etFirstSubjectPracticalAttendance.setText(if (subject.practicalAttendance == "0") "" else subject.practicalAttendance)
            }
            2 -> {
                binding.etSecondSubjectName.setText(subject.name)
                binding.etSecondSubjectUT1Mark.setText(if (subject.ut1 == "0") "" else subject.ut1)
                binding.etSecondSubjectUT2Mark.setText(if (subject.ut2 == "0") "" else subject.ut2)
                binding.etSecondSubjectPBLMark.setText(if (subject.pblMark == "0") "" else subject.pblMark)
                binding.etSecondSubjectUniExamTheory.setText(if (subject.ue == "0") "" else subject.ue)
                binding.etSecondSubjectUniExamIA.setText(if (subject.ia == "0") "" else subject.ia)
                binding.etSecondSubjectUniExamTW.setText(if (subject.tw == "0") "" else subject.tw)
                binding.etSecondSubjectUniExamPR.setText(if (subject.pr == "0") "" else subject.pr)
                binding.etSecondSubjectUniExamOR.setText(if (subject.or == "0") "" else subject.or)
                binding.etSecondSubjectTheoryAttendance.setText(if (subject.theoryAttendance == "0") "" else subject.theoryAttendance)
                binding.etSecondSubjectPracticalAttendance.setText(if (subject.practicalAttendance == "0") "" else subject.practicalAttendance)
            }
            3 -> {
                binding.etThirdSubjectName.setText(subject.name)
                binding.etThirdSubjectUT1Mark.setText(if (subject.ut1 == "0") "" else subject.ut1)
                binding.etThirdSubjectUT2Mark.setText(if (subject.ut2 == "0") "" else subject.ut2)
                binding.etThirdSubjectPBLMark.setText(if (subject.pblMark == "0") "" else subject.pblMark)
                binding.etThirdSubjectUniExamTheory.setText(if (subject.ue == "0") "" else subject.ue)
                binding.etThirdSubjectUniExamIA.setText(if (subject.ia == "0") "" else subject.ia)
                binding.etThirdSubjectUniExamTW.setText(if (subject.tw == "0") "" else subject.tw)
                binding.etThirdSubjectUniExamPR.setText(if (subject.pr == "0") "" else subject.pr)
                binding.etThirdSubjectUniExamOR.setText(if (subject.or == "0") "" else subject.or)
                binding.etThirdSubjectTheoryAttendance.setText(if (subject.theoryAttendance == "0") "" else subject.theoryAttendance)
                binding.etThirdSubjectPracticalAttendance.setText(if (subject.practicalAttendance == "0") "" else subject.practicalAttendance)
            }
            4 -> {
                binding.etFourthSubjectName.setText(subject.name)
                binding.etFourthSubjectUT1Mark.setText(if (subject.ut1 == "0") "" else subject.ut1)
                binding.etFourthSubjectUT2Mark.setText(if (subject.ut2 == "0") "" else subject.ut2)
                binding.etFourthSubjectPBLMark.setText(if (subject.pblMark == "0") "" else subject.pblMark)
                binding.etFourthSubjectUniExamTheory.setText(if (subject.ue == "0") "" else subject.ue)
                binding.etFourthSubjectUniExamIA.setText(if (subject.ia == "0") "" else subject.ia)
                binding.etFourthSubjectUniExamTW.setText(if (subject.tw == "0") "" else subject.tw)
                binding.etFourthSubjectUniExamPR.setText(if (subject.pr == "0") "" else subject.pr)
                binding.etFourthSubjectUniExamOR.setText(if (subject.or == "0") "" else subject.or)
                binding.etFourthSubjectTheoryAttendance.setText(if (subject.theoryAttendance == "0") "" else subject.theoryAttendance)
                binding.etFourthSubjectPracticalAttendance.setText(if (subject.practicalAttendance == "0") "" else subject.practicalAttendance)
            }
            5 -> {
                binding.etFifthSubjectName.setText(subject.name)
                binding.etFifthSubjectUT1Mark.setText(if (subject.ut1 == "0") "" else subject.ut1)
                binding.etFifthSubjectUT2Mark.setText(if (subject.ut2 == "0") "" else subject.ut2)
                binding.etFifthSubjectPBLMark.setText(if (subject.pblMark == "0") "" else subject.pblMark)
                binding.etFifthSubjectUniExamTheory.setText(if (subject.ue == "0") "" else subject.ue)
                binding.etFifthSubjectUniExamIA.setText(if (subject.ia == "0") "" else subject.ia)
                binding.etFifthSubjectUniExamTW.setText(if (subject.tw == "0") "" else subject.tw)
                binding.etFifthSubjectUniExamPR.setText(if (subject.pr == "0") "" else subject.pr)
                binding.etFifthSubjectUniExamOR.setText(if (subject.or == "0") "" else subject.or)
                binding.etFifthSubjectTheoryAttendance.setText(if (subject.theoryAttendance == "0") "" else subject.theoryAttendance)
                binding.etFifthSubjectPracticalAttendance.setText(if (subject.practicalAttendance == "0") "" else subject.practicalAttendance)
            }
            6 -> {
                binding.etSixthSubjectName.setText(subject.name)
                binding.etSixthSubjectUT1Mark.setText(if (subject.ut1 == "0") "" else subject.ut1)
                binding.etSixthSubjectUT2Mark.setText(if (subject.ut2 == "0") "" else subject.ut2)
                binding.etSixthSubjectPBLMark.setText(if (subject.pblMark == "0") "" else subject.pblMark)
                binding.etSixthSubjectUniExamTheory.setText(if (subject.ue == "0") "" else subject.ue)
                binding.etSixthSubjectUniExamIA.setText(if (subject.ia == "0") "" else subject.ia)
                binding.etSixthSubjectUniExamTW.setText(if (subject.tw == "0") "" else subject.tw)
                binding.etSixthSubjectUniExamPR.setText(if (subject.pr == "0") "" else subject.pr)
                binding.etSixthSubjectUniExamOR.setText(if (subject.or == "0") "" else subject.or)
                binding.etSixthSubjectTheoryAttendance.setText(if (subject.theoryAttendance == "0") "" else subject.theoryAttendance)
                binding.etSixthSubjectPracticalAttendance.setText(if (subject.practicalAttendance == "0") "" else subject.practicalAttendance)
            }
        }
    }

    private fun saveMarksData() {
        // Validate data first
        if (!validateMarks()) {
            return
        }

        // Collect all data from form fields
        val semesterTitle = binding.etSemesterTitle.text.toString()

        val subjects = listOf(
            collectSubjectData(1),
            collectSubjectData(2),
            collectSubjectData(3),
            collectSubjectData(4),
            collectSubjectData(5),
            collectSubjectData(6)
        )

        // Here you can save the data to database, SharedPreferences, or send to server
        // For now, just showing a toast
        Toast.makeText(this, "Marks data saved successfully!", Toast.LENGTH_SHORT).show()

        // Optional: Log the data for verification
        println("Semester: $semesterTitle")
        subjects.forEachIndexed { index, subject ->
            if (subject.name.isNotEmpty()) {
                println("Subject ${index + 1}: $subject")
            }
        }
    }

    private fun collectSubjectData(subjectNumber: Int): SubjectData {
        return when (subjectNumber) {
            1 -> SubjectData(
                name = binding.etFirstSubjectName.text.toString(),
                ut1 = binding.etFirstSubjectUT1Mark.text.toString(),
                ut2 = binding.etFirstSubjectUT2Mark.text.toString(),
                pblMark = binding.etFirstSubjectPBLMark.text.toString(),
                ue = binding.etFirstSubjectUniExamTheory.text.toString(),
                ia = binding.etFirstSubjectUniExamIA.text.toString(),
                tw = binding.etFirstSubjectUniExamTW.text.toString(),
                pr = binding.etFirstSubjectUniExamPR.text.toString(),
                or = binding.etFirstSubjectUniExamOR.text.toString(),
                theoryAttendance = binding.etFirstSubjectTheoryAttendance.text.toString(),
                practicalAttendance = binding.etFirstSubjectPracticalAttendance.text.toString()
            )
            2 -> SubjectData(
                name = binding.etSecondSubjectName.text.toString(),
                ut1 = binding.etSecondSubjectUT1Mark.text.toString(),
                ut2 = binding.etSecondSubjectUT2Mark.text.toString(),
                pblMark = binding.etSecondSubjectPBLMark.text.toString(),
                ue = binding.etSecondSubjectUniExamTheory.text.toString(),
                ia = binding.etSecondSubjectUniExamIA.text.toString(),
                tw = binding.etSecondSubjectUniExamTW.text.toString(),
                pr = binding.etSecondSubjectUniExamPR.text.toString(),
                or = binding.etSecondSubjectUniExamOR.text.toString(),
                theoryAttendance = binding.etSecondSubjectTheoryAttendance.text.toString(),
                practicalAttendance = binding.etSecondSubjectPracticalAttendance.text.toString()
            )
            3 -> SubjectData(
                name = binding.etThirdSubjectName.text.toString(),
                ut1 = binding.etThirdSubjectUT1Mark.text.toString(),
                ut2 = binding.etThirdSubjectUT2Mark.text.toString(),
                pblMark = binding.etThirdSubjectPBLMark.text.toString(),
                ue = binding.etThirdSubjectUniExamTheory.text.toString(),
                ia = binding.etThirdSubjectUniExamIA.text.toString(),
                tw = binding.etThirdSubjectUniExamTW.text.toString(),
                pr = binding.etThirdSubjectUniExamPR.text.toString(),
                or = binding.etThirdSubjectUniExamOR.text.toString(),
                theoryAttendance = binding.etThirdSubjectTheoryAttendance.text.toString(),
                practicalAttendance = binding.etThirdSubjectPracticalAttendance.text.toString()
            )
            4 -> SubjectData(
                name = binding.etFourthSubjectName.text.toString(),
                ut1 = binding.etFourthSubjectUT1Mark.text.toString(),
                ut2 = binding.etFourthSubjectUT2Mark.text.toString(),
                pblMark = binding.etFourthSubjectPBLMark.text.toString(),
                ue = binding.etFourthSubjectUniExamTheory.text.toString(),
                ia = binding.etFourthSubjectUniExamIA.text.toString(),
                tw = binding.etFourthSubjectUniExamTW.text.toString(),
                pr = binding.etFourthSubjectUniExamPR.text.toString(),
                or = binding.etFourthSubjectUniExamOR.text.toString(),
                theoryAttendance = binding.etFourthSubjectTheoryAttendance.text.toString(),
                practicalAttendance = binding.etFourthSubjectPracticalAttendance.text.toString()
            )
            5 -> SubjectData(
                name = binding.etFifthSubjectName.text.toString(),
                ut1 = binding.etFifthSubjectUT1Mark.text.toString(),
                ut2 = binding.etFifthSubjectUT2Mark.text.toString(),
                pblMark = binding.etFifthSubjectPBLMark.text.toString(),
                ue = binding.etFifthSubjectUniExamTheory.text.toString(),
                ia = binding.etFifthSubjectUniExamIA.text.toString(),
                tw = binding.etFifthSubjectUniExamTW.text.toString(),
                pr = binding.etFifthSubjectUniExamPR.text.toString(),
                or = binding.etFifthSubjectUniExamOR.text.toString(),
                theoryAttendance = binding.etFifthSubjectTheoryAttendance.text.toString(),
                practicalAttendance = binding.etFifthSubjectPracticalAttendance.text.toString()
            )
            6 -> SubjectData(
                name = binding.etSixthSubjectName.text.toString(),
                ut1 = binding.etSixthSubjectUT1Mark.text.toString(),
                ut2 = binding.etSixthSubjectUT2Mark.text.toString(),
                pblMark = binding.etSixthSubjectPBLMark.text.toString(),
                ue = binding.etSixthSubjectUniExamTheory.text.toString(),
                ia = binding.etSixthSubjectUniExamIA.text.toString(),
                tw = binding.etSixthSubjectUniExamTW.text.toString(),
                pr = binding.etSixthSubjectUniExamPR.text.toString(),
                or = binding.etSixthSubjectUniExamOR.text.toString(),
                theoryAttendance = binding.etSixthSubjectTheoryAttendance.text.toString(),
                practicalAttendance = binding.etSixthSubjectPracticalAttendance.text.toString()
            )
            else -> SubjectData("", "", "", "", "", "", "", "", "", "", "")
        }
    }

    // Clear all fields utility function
    private fun clearAllFields() {


        // Clear Subject 1
        binding.etFirstSubjectName.setText("")
        binding.etFirstSubjectUT1Mark.setText("")
        binding.etFirstSubjectUT2Mark.setText("")
        binding.etFirstSubjectPBLMark.setText("")
        binding.etFirstSubjectUniExamTheory.setText("")
        binding.etFirstSubjectUniExamIA.setText("")
        binding.etFirstSubjectUniExamTW.setText("")
        binding.etFirstSubjectUniExamPR.setText("")
        binding.etFirstSubjectUniExamOR.setText("")
        binding.etFirstSubjectTheoryAttendance.setText("")
        binding.etFirstSubjectPracticalAttendance.setText("")

        // Clear Subject 2
        binding.etSecondSubjectName.setText("")
        binding.etSecondSubjectUT1Mark.setText("")
        binding.etSecondSubjectUT2Mark.setText("")
        binding.etSecondSubjectPBLMark.setText("")
        binding.etSecondSubjectUniExamTheory.setText("")
        binding.etSecondSubjectUniExamIA.setText("")
        binding.etSecondSubjectUniExamTW.setText("")
        binding.etSecondSubjectUniExamPR.setText("")
        binding.etSecondSubjectUniExamOR.setText("")
        binding.etSecondSubjectTheoryAttendance.setText("")
        binding.etSecondSubjectPracticalAttendance.setText("")

        // Clear Subject 3
        binding.etThirdSubjectName.setText("")
        binding.etThirdSubjectUT1Mark.setText("")
        binding.etThirdSubjectUT2Mark.setText("")
        binding.etThirdSubjectPBLMark.setText("")
        binding.etThirdSubjectUniExamTheory.setText("")
        binding.etThirdSubjectUniExamIA.setText("")
        binding.etThirdSubjectUniExamTW.setText("")
        binding.etThirdSubjectUniExamPR.setText("")
        binding.etThirdSubjectUniExamOR.setText("")
        binding.etThirdSubjectTheoryAttendance.setText("")
        binding.etThirdSubjectPracticalAttendance.setText("")

        // Clear Subject 4
        binding.etFourthSubjectName.setText("")
        binding.etFourthSubjectUT1Mark.setText("")
        binding.etFourthSubjectUT2Mark.setText("")
        binding.etFourthSubjectPBLMark.setText("")
        binding.etFourthSubjectUniExamTheory.setText("")
        binding.etFourthSubjectUniExamIA.setText("")
        binding.etFourthSubjectUniExamTW.setText("")
        binding.etFourthSubjectUniExamPR.setText("")
        binding.etFourthSubjectUniExamOR.setText("")
        binding.etFourthSubjectTheoryAttendance.setText("")
        binding.etFourthSubjectPracticalAttendance.setText("")

        // Clear Subject 5
        binding.etFifthSubjectName.setText("")
        binding.etFifthSubjectUT1Mark.setText("")
        binding.etFifthSubjectUT2Mark.setText("")
        binding.etFifthSubjectPBLMark.setText("")
        binding.etFifthSubjectUniExamTheory.setText("")
        binding.etFifthSubjectUniExamIA.setText("")
        binding.etFifthSubjectUniExamTW.setText("")
        binding.etFifthSubjectUniExamPR.setText("")
        binding.etFifthSubjectUniExamOR.setText("")
        binding.etFifthSubjectTheoryAttendance.setText("")
        binding.etFifthSubjectPracticalAttendance.setText("")

        // Clear Subject 6
        binding.etSixthSubjectName.setText("")
        binding.etSixthSubjectUT1Mark.setText("")
        binding.etSixthSubjectUT2Mark.setText("")
        binding.etSixthSubjectPBLMark.setText("")
        binding.etSixthSubjectUniExamTheory.setText("")
        binding.etSixthSubjectUniExamIA.setText("")
        binding.etSixthSubjectUniExamTW.setText("")
        binding.etSixthSubjectUniExamPR.setText("")
        binding.etSixthSubjectUniExamOR.setText("")
        binding.etSixthSubjectTheoryAttendance.setText("")
        binding.etSixthSubjectPracticalAttendance.setText("")
    }

    // Basic validation function
    private fun validateMarks(): Boolean {
        val semesterTitle = binding.etSemesterTitle.text.toString().trim()

        if (semesterTitle.isEmpty()) {
            Toast.makeText(this, "Please enter semester title", Toast.LENGTH_SHORT).show()
            return false
        }

        // You can add more validation logic here
        // For example, check if marks are within valid range (0-100)
        return true
    }

    // Export data to CSV format (bonus feature)
    private fun exportToCSV() {
        try {
            val csvContent = StringBuilder()

            // Add semester title
            csvContent.append("${binding.etSemesterTitle.text},,,,,,,,,,,\n")

            // Add header
            csvContent.append("Subject,UT-1,UT-2,PBL Mark,UE,IA,TW,PR,OR,Theory Attendence,Practical Attendence,\n")

            // Add subject data
            val subjects = listOf(
                collectSubjectData(1),
                collectSubjectData(2),
                collectSubjectData(3),
                collectSubjectData(4),
                collectSubjectData(5),
                collectSubjectData(6)
            )

            subjects.forEach { subject ->
                if (subject.name.isNotEmpty()) {
                    csvContent.append("${subject.name},${subject.ut1},${subject.ut2},${subject.pblMark},${subject.ue},${subject.ia},${subject.tw},${subject.pr},${subject.or},${subject.theoryAttendance},${subject.practicalAttendance},\n")
                }
            }

            // Here you would typically save to file or share
            // For demonstration, just log the content
            println("CSV Export:\n$csvContent")
            Toast.makeText(this, "Data exported to CSV format (check logs)", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(this, "Error exporting to CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}