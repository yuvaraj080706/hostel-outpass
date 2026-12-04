import StudentsPanel from '../components/StudentsPanel.jsx';

export default function AdminDashboard() {
  return (
    <div>
      <h2>Students</h2>
      <p className="muted">Upload photos so guards can match the face to the pass, and manage the blacklist.</p>
      <StudentsPanel canUploadPhoto />
    </div>
  );
}
