import { ArrowRight, Code2, ShieldCheck, Trophy } from "lucide-react";
import ThemeToggle from "../../components/common/ThemeToggle";

function LandingPage() {
  return (
    <div
      style={{
        minHeight: "100vh",
        background: "var(--bg-primary)",
        color: "var(--text-primary)",
      }}
    >
      <header
        style={{
          height: "72px",
          padding: "0 6%",
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          borderBottom: "1px solid var(--border-color)",
        }}
      >
        <h2 style={{ color: "var(--color-primary)" }}>
          <Code2 size={23} style={{ verticalAlign: "middle" }} /> HackTrack
        </h2>

        <div style={{ display: "flex", alignItems: "center", gap: "16px" }}>
          <ThemeToggle />
          <button
            style={{
              padding: "10px 20px",
              borderRadius: "8px",
              border: "none",
              background: "var(--color-primary)",
              color: "#FFFFFF",
            }}
          >
            Sign In
          </button>
        </div>
      </header>

      <main
        style={{
          maxWidth: "1100px",
          margin: "0 auto",
          padding: "100px 24px",
          textAlign: "center",
        }}
      >
        <span style={{ color: "var(--color-accent)", fontWeight: 600 }}>
          ONE PLATFORM. EVERY HACKATHON.
        </span>

        <h1 style={{ fontSize: "clamp(38px, 6vw, 64px)", margin: "24px 0" }}>
          Your Hackathon Journey,
          <br />
          <span style={{ color: "var(--color-primary)" }}>
            Tracked & Verified.
          </span>
        </h1>

        <p
          style={{
            maxWidth: "650px",
            margin: "0 auto",
            color: "var(--text-secondary)",
            fontSize: "17px",
            lineHeight: 1.8,
          }}
        >
          Discover hackathons, build teams, verify participation and showcase
          your achievements — all in one centralized platform.
        </p>

        <button
          style={{
            marginTop: "32px",
            padding: "14px 26px",
            borderRadius: "8px",
            border: "none",
            background: "var(--color-primary)",
            color: "#FFFFFF",
            fontWeight: 600,
            display: "inline-flex",
            alignItems: "center",
            gap: "10px",
          }}
        >
          Get Started <ArrowRight size={18} />
        </button>

        <section
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
            gap: "20px",
            marginTop: "80px",
          }}
        >
          {[
            {
              icon: <Code2 size={28} />,
              title: "Discover Hackathons",
              description: "Explore opportunities across colleges and domains.",
            },
            {
              icon: <ShieldCheck size={28} />,
              title: "Verified Participation",
              description: "Secure registration, payments and QR attendance.",
            },
            {
              icon: <Trophy size={28} />,
              title: "Track Achievements",
              description: "Build a verified record of your hackathon journey.",
            },
          ].map((feature) => (
            <div
              key={feature.title}
              style={{
                padding: "28px",
                background: "var(--bg-card)",
                border: "1px solid var(--border-color)",
                borderRadius: "12px",
                textAlign: "left",
              }}
            >
              <div style={{ color: "var(--color-accent)" }}>{feature.icon}</div>
              <h3>{feature.title}</h3>
              <p style={{ color: "var(--text-secondary)", lineHeight: 1.6 }}>
                {feature.description}
              </p>
            </div>
          ))}
        </section>
      </main>
    </div>
  );
}

export default LandingPage;
