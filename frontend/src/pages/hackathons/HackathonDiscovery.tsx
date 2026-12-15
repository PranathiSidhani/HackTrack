import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import {
  Search,
  MapPin,
  CalendarDays,
  Users,
  SlidersHorizontal,
  ChevronLeft,
  ChevronRight,
  RefreshCw,
} from "lucide-react";

import { searchHackathons } from "../../services/hackathonService";

import type {
  HackathonSearchParams,
  HackathonMode,
} from "../../types/hackathons/hackathon";

import "./HackathonDiscovery.css";

function HackathonDiscovery() {
  const navigate = useNavigate();

  const [keyword, setKeyword] = useState("");
  const [domain, setDomain] = useState("");
  const [city, setCity] = useState("");
  const [mode, setMode] = useState("");

  const [filters, setFilters] = useState<HackathonSearchParams>({
    page: 0,
    size: 9,
    sortBy: "startDate",
    direction: "asc",
  });

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ["hackathons", filters],
    queryFn: () => searchHackathons(filters),
  });

  const handleSearch = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    setFilters((current) => ({
      ...current,
      keyword: keyword.trim() || undefined,
      domain: domain.trim() || undefined,
      city: city.trim() || undefined,
      mode: (mode || undefined) as HackathonMode | undefined,
      page: 0,
    }));
  };

  const clearFilters = () => {
    setKeyword("");
    setDomain("");
    setCity("");
    setMode("");

    setFilters({
      page: 0,
      size: 9,
      sortBy: "startDate",
      direction: "asc",
    });
  };

  const changePage = (page: number) => {
    setFilters((current) => ({
      ...current,
      page,
    }));
  };

  const formatDate = (date: string) =>
    new Date(date).toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });

  const formatFee = (fee: number, currency: string) => {
    if (fee === 0) return "Free";

    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: currency || "INR",
      maximumFractionDigits: 0,
    }).format(fee);
  };

  return (
    <section className="discovery-page">
      <div className="discovery-heading">
        <div>
          <span className="discovery-eyebrow">YOUR NEXT BIG OPPORTUNITY</span>
          <h1>Explore Hackathons</h1>
          <p>
            Discover exciting hackathons, build with talented people, and turn
            your ideas into reality.
          </p>
        </div>
      </div>

      <form className="discovery-filters" onSubmit={handleSearch}>
        <div className="filter-search">
          <Search size={19} />
          <input
            type="text"
            placeholder="Search hackathons..."
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
          />
        </div>

        <input
          type="text"
          placeholder="Domain"
          value={domain}
          onChange={(event) => setDomain(event.target.value)}
        />

        <input
          type="text"
          placeholder="City"
          value={city}
          onChange={(event) => setCity(event.target.value)}
        />

        <select value={mode} onChange={(event) => setMode(event.target.value)}>
          <option value="">All modes</option>
          <option value="ONLINE">Online</option>
          <option value="OFFLINE">Offline</option>
          <option value="HYBRID">Hybrid</option>
        </select>

        <button type="submit" className="filter-submit">
          <SlidersHorizontal size={17} />
          Apply
        </button>

        <button
          type="button"
          className="filter-reset"
          onClick={clearFilters}
          aria-label="Clear filters"
          title="Clear filters"
        >
          <RefreshCw size={17} />
        </button>
      </form>

      <div className="discovery-results-heading">
        <div>
          <h2>Available Hackathons</h2>
          <span>
            {data
              ? `${data.totalElements} opportunities found`
              : "Discover opportunities"}
          </span>
        </div>
      </div>

      {isLoading && (
        <div className="discovery-message">Loading hackathons...</div>
      )}

      {isError && (
        <div className="discovery-message discovery-error">
          <p>Unable to load hackathons.</p>
          <p>Check whether the backend is running and try again.</p>
          <button type="button" onClick={() => refetch()}>
            Try again
          </button>
        </div>
      )}

      {!isLoading && !isError && data?.empty && (
        <div className="discovery-message">
          <Search size={32} />
          <h3>No hackathons found</h3>
          <p>Try changing your search or clearing the filters.</p>
          <button type="button" onClick={clearFilters}>
            Clear filters
          </button>
        </div>
      )}

      {!isLoading && !isError && data && data.content.length > 0 && (
        <>
          <div className="hackathon-grid">
            {data.content.map((hackathon) => (
              <article className="hackathon-card" key={hackathon.id}>
                <div className="hackathon-card-top">
                  <span className="hackathon-domain">
                    {hackathon.domain || "General"}
                  </span>

                  <span
                    className={`status-badge status-${hackathon.registrationStatus.toLowerCase()}`}
                  >
                    {hackathon.registrationStatus.replaceAll("_", " ")}
                  </span>
                </div>

                <h3>{hackathon.title}</h3>

                <p className="hackathon-description">{hackathon.description}</p>

                <div className="hackathon-details">
                  <span>
                    <CalendarDays size={16} />
                    {formatDate(hackathon.startDate)}
                  </span>

                  <span>
                    <MapPin size={16} />
                    {hackathon.mode === "ONLINE"
                      ? "Online"
                      : [hackathon.city, hackathon.country]
                          .filter(Boolean)
                          .join(", ") || hackathon.mode}
                  </span>

                  <span>
                    <Users size={16} />
                    {hackathon.minTeamSize}–{hackathon.maxTeamSize} members
                  </span>
                </div>

                <div className="hackathon-card-footer">
                  <div>
                    <span className="fee-label">Registration fee</span>
                    <strong>
                      {formatFee(hackathon.registrationFee, hackathon.currency)}
                    </strong>
                  </div>

                  <button
                    type="button"
                    className="hackathon-view-button"
                    onClick={() => navigate(`/hackathons/${hackathon.id}`)}
                  >
                    View details
                  </button>
                </div>
              </article>
            ))}
          </div>

          <div className="discovery-pagination">
            <button
              type="button"
              disabled={data.first}
              onClick={() => changePage(filters.page! - 1)}
            >
              <ChevronLeft size={17} />
              Previous
            </button>

            <span>
              Page {data.number + 1} of {Math.max(data.totalPages, 1)}
            </span>

            <button
              type="button"
              disabled={data.last}
              onClick={() => changePage(filters.page! + 1)}
            >
              Next
              <ChevronRight size={17} />
            </button>
          </div>
        </>
      )}
    </section>
  );
}

export default HackathonDiscovery;
