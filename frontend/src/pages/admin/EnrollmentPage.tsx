import { useState } from "react";
import { apiClient } from "../../services/apiClient";

export default function EnrollmentPage() {
  const [employeeId, setEmployeeId] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<string | null>(null);

  const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const selectedFile = event.target.files?.[0] || null;
    setFile(selectedFile);
  };

  const handleEnroll = async (event: React.FormEvent) => {
    event.preventDefault();
    setError(null);
    setResult(null);

    if (!employeeId.trim()) {
      setError("Employee ID is required.");
      return;
    }
    if (!file) {
      setError("A face image file is required.");
      return;
    }

    setLoading(true);
    try {
      const formData = new FormData();
      formData.append("file", file);

      const response = await apiClient.post(
        `/api/v1/admin/face/enroll/${employeeId.trim()}`,
        formData,
        {
          headers: {
            "Content-Type": "multipart/form-data",
          },
        }
      );

      setResult(`Enrollment completed: ${JSON.stringify(response.data)}`);
    } catch (known: unknown) {
      const message =
        known instanceof Error ? known.message : "Enrollment failed. Please try again.";
      setError(message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="enrollment-page">
      <div className="page-header-row">
        <h1>Face Enrollment</h1>
      </div>

      <div className="enrollment-intro panel">
        <h2>Enroll Employee Face</h2>
        <p>
          Face enrollment is performed through the Java backend, which orchestrates the face
          recognition service. Select an employee and upload a clear face image to begin enrollment.
        </p>
        <p>
          Camera capture and guided enrollment will be available in a later milestone. For now,
          use the employee management page to find an employee ID.
        </p>
      </div>

      <div className="enrollment-form panel">
        <h2>Start Enrollment</h2>
        <form onSubmit={handleEnroll} className="enroll-form">
          <div className="field">
            <label>Employee ID</label>
            <input
              type="text"
              value={employeeId}
              onChange={(e) => setEmployeeId(e.target.value)}
              placeholder="Enter employee UUID"
              disabled={loading}
            />
          </div>
          <div className="field">
            <label>Face Image File</label>
            <input
              type="file"
              accept="image/*"
              onChange={handleFileChange}
              disabled={loading}
              required
            />
          </div>
          {error && <p className="error-message">{error}</p>}
          {result && <p className="success-message">{result}</p>}
          <div className="form-actions">
            <button type="button" className="button" onClick={() => { setError(null); setResult(null); }} disabled={loading}>
              Clear
            </button>
            <button type="submit" className="button button-primary" disabled={loading}>
              {loading ? "Enrolling..." : "Enroll Face"}
            </button>
          </div>
        </form>
      </div>

      <div className="enrollment-info panel">
        <h2>How Enrollment Works</h2>
        <ol>
          <li>The admin selects an employee and uploads a face image.</li>
          <li>The Java backend sends the image to the face recognition service.</li>
          <li>A face embedding is generated and stored securely.</li>
          <li>The employee can then verify attendance using face + GPS verification.</li>
        </ol>
        <p className="note">
          Note: The browser never calls the Python face service directly. All enrollment requests
          go through the Java backend.
        </p>
      </div>
    </div>
  );
}
