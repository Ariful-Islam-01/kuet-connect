document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("jobApplyForm");
    const resumeInput = document.getElementById("resumeInput");
    const errorBox = document.getElementById("resumeClientError");

    if (!form || !resumeInput || !errorBox) {
        return;
    }

    const maxBytes = 2 * 1024 * 1024; // 2 MiB

    function validateFile() {
        errorBox.classList.add("d-none");
        errorBox.textContent = "";

        const file = resumeInput.files && resumeInput.files[0];
        if (!file) {
            return true;
        }

        const name = file.name.toLowerCase();
        if (!name.endsWith(".pdf")) {
            errorBox.textContent = "Only PDF files (.pdf) are allowed.";
            errorBox.classList.remove("d-none");
            return false;
        }

        if (file.size > maxBytes) {
            errorBox.textContent = "Resume file size must not exceed 2 MB.";
            errorBox.classList.remove("d-none");
            return false;
        }

        return true;
    }

    resumeInput.addEventListener("change", validateFile);

    form.addEventListener("submit", function (event) {
        if (!validateFile()) {
            event.preventDefault();
        }
    });
});

