import { Link } from "react-router-dom";

export default function UnauthorizedPage() {
  return (
    <main className="page">
      <section className="panel">
        <p className="eyebrow">MASHCOD</p>
        <h1>Not authorized</h1>
        <p>You do not have permission to view this area.</p>
        <Link to="/login" className="button">
          Go to sign in
        </Link>
      </section>
    </main>
  );
}
