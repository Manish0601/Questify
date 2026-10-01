// create_quiz.js

function selectMode(mode) {
    const topicTab = document.getElementById("tab-topic");
    const pdfTab = document.getElementById("tab-pdf");
    const topicPanel = document.getElementById("panel-topic");
    const pdfPanel = document.getElementById("panel-pdf");
    const modeInput = document.getElementById("modeInput");

    if (mode === "pdf") {
        topicTab.classList.remove("active");
        pdfTab.classList.add("active");
        topicPanel.classList.remove("active");
        pdfPanel.classList.add("active");
    } else {
        pdfTab.classList.remove("active");
        topicTab.classList.add("active");
        pdfPanel.classList.remove("active");
        topicPanel.classList.add("active");
    }

    modeInput.value = mode;
}
