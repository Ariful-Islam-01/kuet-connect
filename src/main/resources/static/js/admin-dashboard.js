document.addEventListener("DOMContentLoaded", function () {
    const ANALYTICS_URL = "/api/admin/analytics/departments";

    const loadingEl = document.getElementById("analyticsLoading");
    const errorEl = document.getElementById("analyticsError");
    const errorMsgEl = document.getElementById("analyticsErrorMessage");
    const emptyEl = document.getElementById("analyticsEmpty");
    const chartsContainerEl = document.getElementById("analyticsChartsContainer");
    const statusTextEl = document.getElementById("analyticsStatusText");
    const refreshBtn = document.getElementById("refreshAnalyticsBtn");

    let distributionChart = null;
    let verificationDoughnutChart = null;
    let stackedVerificationChart = null;

    function destroyExistingCharts() {
        if (distributionChart) {
            distributionChart.destroy();
            distributionChart = null;
        }
        if (verificationDoughnutChart) {
            verificationDoughnutChart.destroy();
            verificationDoughnutChart = null;
        }
        if (stackedVerificationChart) {
            stackedVerificationChart.destroy();
            stackedVerificationChart = null;
        }
    }

    function showLoading() {
        loadingEl.classList.remove("d-none");
        errorEl.classList.add("d-none");
        emptyEl.classList.add("d-none");
        chartsContainerEl.classList.add("d-none");
        if (statusTextEl) {
            statusTextEl.textContent = "Loading analytics...";
        }
    }

    function showError(message) {
        loadingEl.classList.add("d-none");
        chartsContainerEl.classList.add("d-none");
        emptyEl.classList.add("d-none");
        errorMsgEl.textContent = message;
        errorEl.classList.remove("d-none");
        if (statusTextEl) {
            statusTextEl.textContent = "Failed to load";
        }
    }

    function showEmpty() {
        loadingEl.classList.add("d-none");
        errorEl.classList.add("d-none");
        chartsContainerEl.classList.add("d-none");
        emptyEl.classList.remove("d-none");
        if (statusTextEl) {
            statusTextEl.textContent = "0 alumni records";
        }
    }

    function renderCharts(data) {
        destroyExistingCharts();

        loadingEl.classList.add("d-none");
        errorEl.classList.add("d-none");
        emptyEl.classList.add("d-none");
        chartsContainerEl.classList.remove("d-none");

        const labels = data.chartLabels || [];
        const totalCounts = data.chartTotalCounts || [];
        const verifiedCounts = data.chartVerifiedCounts || [];
        const unverifiedCounts = data.chartUnverifiedCounts || [];
        const colors = data.chartColors || [];

        if (statusTextEl) {
            statusTextEl.textContent = "Total Alumni: " + (data.totalAlumni || 0);
        }

        // Chart 1: Department-wise Alumni Distribution (Bar)
        const distCtx = document.getElementById("departmentDistributionChart").getContext("2d");
        distributionChart = new Chart(distCtx, {
            type: "bar",
            data: {
                labels: labels,
                datasets: [{
                    label: "Alumni Count",
                    data: totalCounts,
                    backgroundColor: colors,
                    borderRadius: 6
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { display: false },
                    title: {
                        display: true,
                        text: "Alumni Count by Department"
                    },
                    tooltip: { enabled: true }
                },
                scales: {
                    x: { title: { display: true, text: "Department" } },
                    y: {
                        beginAtZero: true,
                        ticks: { precision: 0 },
                        title: { display: true, text: "Alumni Count" }
                    }
                }
            }
        });

        // Chart 2: Verified vs Unverified Alumni (Doughnut)
        const doughnutCtx = document.getElementById("verificationDoughnutChart").getContext("2d");
        verificationDoughnutChart = new Chart(doughnutCtx, {
            type: "doughnut",
            data: {
                labels: ["Verified Alumni", "Unverified Alumni"],
                datasets: [{
                    data: [data.totalVerifiedAlumni || 0, data.totalUnverifiedAlumni || 0],
                    backgroundColor: ["#198754", "#6c757d"],
                    borderWidth: 2
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { position: "bottom" },
                    title: {
                        display: true,
                        text: "Overall Verification Ratio"
                    },
                    tooltip: { enabled: true }
                }
            }
        });

        // Chart 3: Department-wise Verification (Stacked Bar)
        const stackedCtx = document.getElementById("departmentVerificationStackedChart").getContext("2d");
        stackedVerificationChart = new Chart(stackedCtx, {
            type: "bar",
            data: {
                labels: labels,
                datasets: [
                    {
                        label: "Verified",
                        data: verifiedCounts,
                        backgroundColor: "#198754",
                        borderRadius: 4
                    },
                    {
                        label: "Unverified",
                        data: unverifiedCounts,
                        backgroundColor: "#adb5bd",
                        borderRadius: 4
                    }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { position: "top" },
                    title: {
                        display: true,
                        text: "Verified vs Unverified Alumni per Department"
                    },
                    tooltip: {
                        mode: "index",
                        intersect: false
                    }
                },
                scales: {
                    x: {
                        stacked: true,
                        title: { display: true, text: "Department" }
                    },
                    y: {
                        stacked: true,
                        beginAtZero: true,
                        ticks: { precision: 0 },
                        title: { display: true, text: "Alumni Count" }
                    }
                }
            }
        });
    }

    async function loadAnalytics() {
        if (typeof Chart === "undefined") {
            showError("Chart.js library failed to load.");
            return;
        }
        showLoading();
        try {
            const response = await fetch(ANALYTICS_URL, {
                headers: { "Accept": "application/json" }
            });
            if (!response.ok) {
                throw new Error("Server returned HTTP " + response.status);
            }
            const data = await response.json();
            if (!data || !data.departments || data.departments.length === 0 || (data.totalAlumni || 0) === 0) {
                destroyExistingCharts();
                showEmpty();
                return;
            }
            renderCharts(data);
        } catch (err) {
            destroyExistingCharts();
            showError("Failed to load department analytics: " + err.message);
        }
    }

    if (refreshBtn) {
        refreshBtn.addEventListener("click", loadAnalytics);
    }

    loadAnalytics();
});
