import {
  ArrowRight,
  ArrowUpRight,
  Award,
  BarChart3,
  CalendarDays,
  CheckCircle2,
  Code2,
  GraduationCap,
  ShieldCheck,
  Users,
  Trophy,
  ClipboardCheck,
  Zap,
} from "lucide-react";

import { Link } from "react-router-dom";
import ThemeToggle from "../../components/common/ThemeToggle";
import "./LandingPage.css";

const features = [
  {
    icon: CalendarDays,
    title: "Discover Hackathons",
    description:
      "Explore hackathons across colleges, domains, locations and opportunities.",
  },
  {
    icon: Users,
    title: "Build Your Team",
    description:
      "Create teams, invite members and manage registrations from one place.",
  },
  {
    icon: ShieldCheck,
    title: "Verified Participation",
    description:
      "Secure payments, individual QR tickets and identity-verified attendance.",
  },
  {
    icon: ClipboardCheck,
    title: "Transparent Evaluation",
    description:
      "Structured jury assessments with customizable evaluation criteria.",
  },
  {
    icon: GraduationCap,
    title: "College Tracking",
    description:
      "Give institutions visibility into their students' participation and outcomes.",
  },
  {
    icon: Trophy,
    title: "Achievement Passport",
    description:
      "Build a verified record of hackathon participation, performance and awards.",
  },
];

const steps = [
  {
    number: "01",
    title: "Discover",
    description: "Find hackathons that match your interests and skills.",
  },
  {
    number: "02",
    title: "Collaborate",
    description: "Create a team, invite teammates and register together.",
  },
  {
    number: "03",
    title: "Participate",
    description: "Verify attendance and track every round of your journey.",
  },
  {
    number: "04",
    title: "Achieve",
    description: "Get recognized through verified results and achievements.",
  },
];

function LandingPage() {
  return (
    <div className="landing-page">
      <header className="landing-header">
        <Link to="/" className="landing-brand">
          <div className="brand-icon">
            <Code2 size={23} />
          </div>
          <span>HackTrack</span>
        </Link>

        <nav className="landing-nav">
          <a href="#features">Features</a>
          <a href="#how-it-works">How it works</a>
          <a href="#institutions">For colleges</a>
        </nav>

        <div className="landing-header-actions">
          <ThemeToggle />

          {/* <Link to="/login?portal=organizer" className="landing-signin">
            Organizer Portal
          </Link>

          <Link to="/organizer/apply" className="landing-signin">
            Apply as Organizer
          </Link> */}

          <Link to="/organizer/application-status" className="landing-signin">
            Application Status
          </Link>

          <Link to="/login" className="landing-signin">
            Sign In
          </Link>

          <Link to="/login" className="landing-nav-cta">
            Get Started <ArrowRight size={16} />
          </Link>
        </div>
      </header>

      <main>
        {/* Hero */}
        <section className="landing-hero">
          <div className="hero-content">
            <div className="hero-badge">
              <Zap size={14} />
              ONE PLATFORM. EVERY HACKATHON.
            </div>

            <h1>
              Your Hackathon Journey,
              <span> Tracked & Verified.</span>
            </h1>

            <p className="hero-description">
              Discover opportunities, build winning teams, verify your
              participation and showcase your achievements — all through one
              connected platform.
            </p>

            <div className="hero-actions">
              <Link to="/login" className="primary-cta">
                Get Started <ArrowRight size={18} />
              </Link>

              <a href="#features" className="secondary-cta">
                Explore Platform <ArrowUpRight size={17} />
              </a>
            </div>

            <div className="hero-trust">
              <ShieldCheck size={17} />
              <span>Verified participation. Transparent performance.</span>
            </div>
          </div>

          {/* Dashboard preview */}
          <div className="hero-visual">
            <div className="visual-glow" />

            <div className="preview-window">
              <div className="preview-topbar">
                <div className="preview-brand">
                  <div className="preview-brand-icon">
                    <Code2 size={15} />
                  </div>
                  <span>HackTrack</span>
                </div>

                <div className="preview-window-dots">
                  <i />
                  <i />
                  <i />
                </div>
              </div>

              <div className="preview-body">
                <div className="preview-greeting">
                  <div>
                    <span>STUDENT OVERVIEW</span>
                    <h3>Your Dashboard</h3>
                    <p>Your hackathon journey at a glance.</p>
                  </div>
                  <div className="preview-avatar">S</div>
                </div>

                <div className="preview-stats">
                  <div className="preview-stat">
                    <CalendarDays size={18} />
                    <span>Registrations</span>
                    <strong>03</strong>
                  </div>

                  <div className="preview-stat">
                    <Users size={18} />
                    <span>Team Members</span>
                    <strong>04</strong>
                  </div>

                  <div className="preview-stat">
                    <Trophy size={18} />
                    <span>Achievements</span>
                    <strong>02</strong>
                  </div>
                </div>

                <div className="preview-event">
                  <div className="preview-event-heading">
                    <strong>Hackathon Progress</strong>
                    <span>Sample preview</span>
                  </div>

                  <div className="preview-event-card">
                    <div className="event-icon">
                      <Code2 size={19} />
                    </div>

                    <div className="event-details">
                      <strong>Innovation Challenge</strong>
                      <span>Team registration confirmed</span>
                    </div>

                    <CheckCircle2 size={19} className="event-check" />
                  </div>

                  <div className="preview-progress">
                    <div>
                      <span>Participation progress</span>
                      <strong>75%</strong>
                    </div>

                    <div className="progress-track">
                      <div className="progress-fill" />
                    </div>
                  </div>
                </div>

                <div className="preview-footer">
                  <ShieldCheck size={15} />
                  <span>One platform. Verified achievements.</span>
                </div>
              </div>
            </div>

            <div className="floating-card floating-card-top">
              <div className="floating-icon">
                <ShieldCheck size={19} />
              </div>
              <div>
                <strong>Verified</strong>
                <span>Participation</span>
              </div>
            </div>

            <div className="floating-card floating-card-bottom">
              <div className="floating-icon trophy-icon">
                <Award size={19} />
              </div>
              <div>
                <strong>Achievement</strong>
                <span>Unlocked</span>
              </div>
            </div>
          </div>
        </section>

        {/* Platform introduction */}
        <section className="landing-intro">
          <p>BUILT FOR THE ENTIRE HACKATHON ECOSYSTEM</p>

          <div className="intro-roles">
            <span>
              <Users size={17} /> Students
            </span>
            <span>
              <Code2 size={17} /> Organizers
            </span>
            <span>
              <GraduationCap size={17} /> Colleges
            </span>
            <span>
              <ShieldCheck size={17} /> Jury Members
            </span>
          </div>
        </section>

        {/* Features */}
        <section className="landing-section" id="features">
          <div className="section-heading">
            <span className="section-eyebrow">ONE CONNECTED ECOSYSTEM</span>
            <h2>Everything your hackathon journey needs.</h2>
            <p>
              From discovering events to tracking achievements, bring every
              stage of the hackathon experience together.
            </p>
          </div>

          <div className="feature-grid">
            {features.map((feature) => {
              const Icon = feature.icon;

              return (
                <article className="feature-card" key={feature.title}>
                  <div className="feature-icon">
                    <Icon size={23} />
                  </div>
                  <h3>{feature.title}</h3>
                  <p>{feature.description}</p>
                  <ArrowUpRight size={17} className="feature-arrow" />
                </article>
              );
            })}
          </div>
        </section>

        {/* How it works */}
        <section className="how-section" id="how-it-works">
          <div className="section-heading">
            <span className="section-eyebrow">YOUR JOURNEY STARTS HERE</span>
            <h2>From your first registration to your next achievement.</h2>
            <p>A simple, connected experience for every participant.</p>
          </div>

          <div className="steps-grid">
            {steps.map((step) => (
              <article className="step-card" key={step.number}>
                <span className="step-number">{step.number}</span>
                <h3>{step.title}</h3>
                <p>{step.description}</p>
              </article>
            ))}
          </div>
        </section>

        {/* College section */}
        <section className="institution-section" id="institutions">
          <div className="institution-icon">
            <BarChart3 size={30} />
          </div>

          <div className="institution-content">
            <span className="section-eyebrow">
              FOR EDUCATIONAL INSTITUTIONS
            </span>
            <h2>Every student's journey deserves to be seen.</h2>
            <p>
              Help colleges track student registrations, verified attendance,
              hackathon participation, qualifications and achievements through a
              dedicated institutional dashboard.
            </p>
          </div>

          <div className="institution-decoration">
            <GraduationCap size={100} />
          </div>
        </section>

        {/* Final CTA */}
        <section className="final-cta">
          <span className="section-eyebrow">YOUR NEXT IDEA STARTS HERE</span>
          <h2>Ready to make your mark?</h2>
          <p>
            Find your next hackathon, bring your team together and let your
            achievements speak for themselves.
          </p>
          <Link to="/login" className="primary-cta">
            Join HackTrack <ArrowRight size={18} />
          </Link>
        </section>
      </main>

      <footer className="landing-footer">
        <Link to="/" className="landing-brand">
          <div className="brand-icon">
            <Code2 size={20} />
          </div>
          <span>HackTrack</span>
        </Link>

        <p>One Platform. Every Hackathon. Verified Participation.</p>

        <span className="footer-copyright">
          © 2026 HackTrack. All rights reserved.
        </span>
      </footer>
    </div>
  );
}

export default LandingPage;
