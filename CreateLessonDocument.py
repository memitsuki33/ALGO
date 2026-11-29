from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Inches, Pt, RGBColor


OUTPUT = r"C:\ALGO\The_4_Main_Ways_to_Design_Algorithms.docx"

ATTACHMENTS = [
    r"C:\Users\ASUS ROG ZEPHYRUSG15\AppData\Roaming\Code\agentSessionData\4f6fb00c-779d-4b37-b9aa-95d48be02fc4\attachments\767ced00-5cc3-40db-8592-333588cfe920\Pasted Image.png",
    r"C:\Users\ASUS ROG ZEPHYRUSG15\AppData\Roaming\Code\agentSessionData\4f6fb00c-779d-4b37-b9aa-95d48be02fc4\attachments\dd3658ef-86eb-4b14-bfc2-012e9de52849\Pasted Image 2.png",
    r"C:\Users\ASUS ROG ZEPHYRUSG15\AppData\Roaming\Code\agentSessionData\4f6fb00c-779d-4b37-b9aa-95d48be02fc4\attachments\6707f5c1-cfec-4913-8e2d-409c5f68d040\Pasted Image 3.png",
    r"C:\Users\ASUS ROG ZEPHYRUSG15\AppData\Roaming\Code\agentSessionData\4f6fb00c-779d-4b37-b9aa-95d48be02fc4\attachments\81d25b3f-6c5b-49fb-b521-dc5b3072324f\Pasted Image 4.png",
    r"C:\Users\ASUS ROG ZEPHYRUSG15\AppData\Roaming\Code\agentSessionData\4f6fb00c-779d-4b37-b9aa-95d48be02fc4\attachments\69184765-eb3d-4cbb-a43a-8ddf540000b6\Pasted Image 5.png",
]


def set_cell_shading(cell, color):
    tc_pr = cell._tc.get_or_add_tcPr()
    from docx.oxml import OxmlElement
    shd = OxmlElement("w:shd")
    shd.set("{http://schemas.openxmlformats.org/wordprocessingml/2006/main}fill", color)
    tc_pr.append(shd)


def add_heading(document, text, level=1):
    paragraph = document.add_heading(text, level=level)
    paragraph.paragraph_format.space_before = Pt(8)
    paragraph.paragraph_format.space_after = Pt(4)
    return paragraph


def add_bullets(document, items, style="List Bullet"):
    for item in items:
        document.add_paragraph(item, style=style)


def add_code(document, code):
    paragraph = document.add_paragraph()
    paragraph.style = document.styles["No Spacing"]
    paragraph.paragraph_format.left_indent = Inches(0.25)
    paragraph.paragraph_format.right_indent = Inches(0.25)
    run = paragraph.add_run(code)
    run.font.name = "Consolas"
    run.font.size = Pt(9)
    run.font.color.rgb = RGBColor(220, 235, 255)
    shd = paragraph._p.get_or_add_pPr()
    from docx.oxml import OxmlElement
    shade = OxmlElement("w:shd")
    shade.set("{http://schemas.openxmlformats.org/wordprocessingml/2006/main}fill", "0B1F3A")
    shd.append(shade)


document = Document()
section = document.sections[0]
section.top_margin = Inches(0.65)
section.bottom_margin = Inches(0.65)
section.left_margin = Inches(0.75)
section.right_margin = Inches(0.75)

styles = document.styles
styles["Normal"].font.name = "Calibri"
styles["Normal"].font.size = Pt(10.5)

title = document.add_paragraph()
title.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = title.add_run("The 4 Main Ways to Design Algorithms")
run.bold = True
run.font.size = Pt(26)
run.font.color.rgb = RGBColor(28, 62, 119)

subtitle = document.add_paragraph()
subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = subtitle.add_run("Algorithm Learning Lab - Student Lesson Notes")
run.italic = True
run.font.size = Pt(12)
run.font.color.rgb = RGBColor(80, 90, 105)

document.add_paragraph(
    "Lesson overview: Learn how algorithms solve problems using clear English descriptions, "
    "Java examples, interactive demonstrations, and a comparison of the four major design paradigms."
)

add_heading(document, "Learning Objectives", 2)
add_bullets(document, [
    "Describe iterative, recursive, brute-force, and divide-and-conquer algorithms.",
    "Identify which algorithm design method is appropriate for a given problem.",
    "Explain stopping conditions, memory use, and common examples for each method.",
    "Compare the strengths and limitations of the four paradigms.",
])

add_heading(document, "1. Iterative Algorithm (Using a Loop)", 1)
document.add_paragraph(
    "An iterative algorithm solves a problem by repeating instructions in a loop. "
    "The loop updates one or more variables until a stopping condition becomes true."
)

table = document.add_table(rows=1, cols=3)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
headings = ["What it is", "When to use it", "Advantages"]
for cell, text in zip(table.rows[0].cells, headings):
    cell.text = text
    set_cell_shading(cell, "DCE6F5")
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER

row = table.add_row().cells
row[0].text = "A finite loop repeats actions and updates the answer until the loop ends."
row[1].text = "Counting, sums, arrays, lists, input processing, and traversing data structures."
row[2].text = "Memory efficient, straightforward to read, and usually easy to stop and debug."

add_heading(document, "Java Example: Sum of Integers", 2)
add_code(document, "public static int sum(int n) {\n"
                   "    int total = 0;\n"
                   "    for (int i = 1; i <= n; i++) {\n"
                   "        total += i;\n"
                   "    }\n"
                   "    return total;\n"
                   "}")
document.add_paragraph("Memory: O(1). The loop typically stores one accumulator and a counter.")
document.add_picture(ATTACHMENTS[0], width=Inches(6.6))

add_heading(document, "2. Recursive Algorithm (Calling Itself)", 1)
document.add_paragraph(
    "A recursive algorithm divides a problem into smaller instances of the same problem. "
    "It must include a base case so that recursion eventually stops."
)

table = document.add_table(rows=1, cols=3)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
for cell, text in zip(table.rows[0].cells, ["What it is", "When to use it", "Advantages"]):
    cell.text = text
    set_cell_shading(cell, "DCE6F5")
row = table.add_row().cells
row[0].text = "A function calls itself with smaller input, usually after reducing the problem size."
row[1].text = "Trees, folders, nested structures, mazes, mathematical sequences, and graph searches."
row[2].text = "Clean, short code that directly matches a recursive mathematical or structural definition."

add_heading(document, "Java Example: Factorial", 2)
add_code(document, "public static int factorial(int n) {\n"
                   "    if (n == 0 || n == 1) {\n"
                   "        return 1; // Base case\n"
                   "    }\n"
                   "    return n * factorial(n - 1);\n"
                   "}")
document.add_paragraph(
    "Memory: O(n) for the call stack because each active function call remains on the stack until the base case returns."
)
document.add_picture(ATTACHMENTS[1], width=Inches(6.6))

add_heading(document, "3. Brute Force (Try Everything)", 1)
document.add_paragraph(
    "A brute-force algorithm tests every possible candidate or combination. "
    "It is often simple to understand and guarantees a result only when every candidate is examined correctly."
)

table = document.add_table(rows=1, cols=3)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
for cell, text in zip(table.rows[0].cells, ["What it is", "When to use it", "Advantages"]):
    cell.text = text
    set_cell_shading(cell, "DCE6F5")
row = table.add_row().cells
row[0].text = "Every possible answer or combination is checked in sequence."
row[1].text = "Small search spaces, password verification, simple matching, or unordered data."
row[2].text = "Conceptually simple, easy to verify, and no complex optimization assumptions are required."

add_heading(document, "Java Example: Linear Search", 2)
add_code(document, "public static int linearSearch(int[] values, int target) {\n"
                   "    for (int i = 0; i < values.length; i++) {\n"
                   "        if (values[i] == target) {\n"
                   "            return i;\n"
                   "        }\n"
                   "    }\n"
                   "    return -1;\n"
                   "}")
document.add_paragraph(
    "Time complexity: O(n). In the worst case, every element is inspected. "
    "Memory complexity is O(1) for this implementation."
)
document.add_picture(ATTACHMENTS[2], width=Inches(6.6))

add_heading(document, "4. Divide and Conquer (Cut in Half)", 1)
document.add_paragraph(
    "Divide-and-conquer algorithms split a problem into smaller parts, solve each part recursively, "
    "and combine the results. Binary search uses an ordered array and discards half of the remaining values."
)

table = document.add_table(rows=1, cols=3)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
for cell, text in zip(table.rows[0].cells, ["What it is", "When to use it", "Advantages"]):
    cell.text = text
    set_cell_shading(cell, "DCE6F5")
row = table.add_row().cells
row[0].text = "Divide the problem, solve smaller parts, and combine the partial solutions."
row[1].text = "Searching sorted lists, sorting, merge algorithms, Fast Fourier Transform, and large data processing."
row[2].text = "Often reduces runtime significantly because each step may discard half of the remaining search space."

add_heading(document, "Java Example: Binary Search", 2)
add_code(document, "public static int binarySearch(int[] values, int target) {\n"
                   "    int left = 0;\n"
                   "    int right = values.length - 1;\n"
                   "    while (left <= right) {\n"
                   "        int mid = left + (right - left) / 2;\n"
                   "        if (values[mid] == target) return mid;\n"
                   "        if (values[mid] < target) left = mid + 1;\n"
                   "        else right = mid - 1;\n"
                   "    }\n"
                   "    return -1;\n"
                   "}")
document.add_paragraph("Time complexity: O(log n). Memory complexity is O(1) when implemented iteratively.")
document.add_picture(ATTACHMENTS[3], width=Inches(6.6))

document.add_page_break()
add_heading(document, "Comparison of All Four Paradigms", 1)

comparison = [
    ["Question", "1. Iterative", "2. Recursive", "3. Brute Force", "4. Divide and Conquer"],
    ["Simple description", "Uses loops and updates an answer directly in memory.",
     "A function calls itself with a smaller input.",
     "Tests every candidate until a match is found.",
     "Splits the problem and combines the results."],
    ["When to use", "Counting, totals, arrays, lists, or loops.",
     "Trees, folders, nested structures, and searches.",
     "Small search spaces and simple verification.",
     "Sorted searches, sorting, and large datasets."],
    ["Main advantage", "Very low memory use and easy control flow.",
     "Short, expressive code matching the problem structure.",
     "Guaranteed to examine each candidate if complete.",
     "Usually removes a large part of the problem at every step."],
    ["Memory", "O(1) typical.",
     "O(n) call stack in many implementations.",
     "O(1) to store the current candidate.",
     "O(1) iterative or O(log n) recursive, depending on implementation."],
    ["Typical stopping point", "Loop condition becomes false.",
     "Base case is reached.",
     "A match is found or the candidate list is exhausted.",
     "Item found or search range is empty."],
]

table = document.add_table(rows=len(comparison), cols=5)
table.alignment = WD_TABLE_ALIGNMENT.CENTER
table.style = "Table Grid"
for r, values in enumerate(comparison):
    for c, text in enumerate(values):
        cell = table.rows[r].cells[c]
        cell.text = text
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
        if r == 0:
            set_cell_shading(cell, "355A9E")
            for run in cell.paragraphs[0].runs:
                run.bold = True
                run.font.color.rgb = RGBColor(255, 255, 255)
        elif r % 2 == 0:
            set_cell_shading(cell, "EEF3FA")

add_heading(document, "Quick Review Questions", 2)
add_bullets(document, [
    "Why is a base case necessary in recursion?",
    "Which method is most memory efficient in a typical counting loop?",
    "Why is binary search faster than linear search only for suitable sorted data?",
    "Which algorithm design would you use to traverse a maze?",
])

add_heading(document, "Lesson Summary", 2)
document.add_paragraph(
    "Choose an iterative algorithm for repeated steps that do not require recursive structure. "
    "Choose recursion when the problem naturally contains smaller copies of itself. "
    "Choose brute force when the search space is small or guaranteed correctness is more important than speed. "
    "Choose divide-and-conquer when the problem can be split into independent parts and the results can be combined."
)
document.add_picture(ATTACHMENTS[4], width=Inches(6.6))

document.core_properties.title = "The 4 Main Ways to Design Algorithms"
document.core_properties.subject = "Algorithm design lesson notes"
document.core_properties.author = "Algorithm Learning Lab"
document.save(OUTPUT)
print(OUTPUT)
