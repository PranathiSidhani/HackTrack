import { Construction } from "lucide-react";
import "./OrganizerModulePlaceholder.css";

interface OrganizerModulePlaceholderProps {
  title: string;
}

function OrganizerModulePlaceholder({
  title,
}: OrganizerModulePlaceholderProps) {
  return (
    <section className="organizer-module-page">
      <span className="organizer-module-eyebrow">ORGANIZER WORKSPACE</span>

      <h1>{title}</h1>

      <div className="organizer-module-card">
        <Construction size={38} />

        <h2>{title} module</h2>

        <p>
          This section is being prepared. You will be able to manage your{" "}
          {title.toLowerCase()} here.
        </p>

        <span className="organizer-module-status">
          Module under development
        </span>
      </div>
    </section>
  );
}

export default OrganizerModulePlaceholder;
