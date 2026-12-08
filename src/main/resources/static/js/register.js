// Show student profile fields or lecturer email hint based on selected account type
const accountType = document.getElementById("role");
const studentDetails = document.getElementById("student-details");
const lecturerHelp = document.getElementById("lecturer-help");

function showAccountFields() {
    const isStudent = accountType.value === "STUDENT";
    const isLecturer = accountType.value === "LECTURER";
    studentDetails.hidden = !isStudent;
    studentDetails.disabled = !isStudent;
    if (lecturerHelp) {
        lecturerHelp.hidden = !isLecturer;
    }
    for (const input of studentDetails.querySelectorAll("[data-student-required]")) {
        input.required = isStudent;
    }
}

accountType.addEventListener("change", showAccountFields);
showAccountFields();
