import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { colleges } from "../services/api";
import type { Contact } from "../services/management";

export function ContactFields({ value }: { value?: Contact }) {
  return <>
    <label>College email<input name="email" type="email" maxLength={255} defaultValue={value?.email ?? ""} /></label>
    <label>College phone<input name="phoneNumber" type="tel" maxLength={20} defaultValue={value?.phoneNumber ?? ""} /></label>
    <label className="wide">Website<input name="website" type="url" maxLength={255} placeholder="https://" defaultValue={value?.website ?? ""} /></label>
    <label>Address line 1<input name="addressLine1" maxLength={255} defaultValue={value?.addressLine1 ?? ""} /></label>
    <label>Address line 2<input name="addressLine2" maxLength={255} defaultValue={value?.addressLine2 ?? ""} /></label>
    <label>City<input name="city" maxLength={100} defaultValue={value?.city ?? ""} /></label>
    <label>State<input name="state" maxLength={100} defaultValue={value?.state ?? ""} /></label>
    <label>Country<input name="country" required maxLength={100} defaultValue={value?.country ?? "India"} /></label>
    <label>Postal code<input name="postalCode" maxLength={20} defaultValue={value?.postalCode ?? ""} /></label>
  </>;
}

export function CollegePicker({ initial, department, academic = false }: {
  initial?: string; department?: string | null; academic?: boolean;
}) {
  const [search, setSearch] = useState("");
  const [selected, setSelected] = useState(initial ?? "");
  const lookup = useQuery({ queryKey: ["verified-colleges"], queryFn: colleges });
  const options = lookup.data?.filter(c => c.name.toLowerCase().includes(search.trim().toLowerCase())) ?? [];
  const college = options.find(c => c.id === selected);
  return <>
    <label className="wide">Search colleges
      <input type="search" value={search} placeholder="Search by college name" onChange={event => {
        setSearch(event.target.value);
        setSelected("");
      }} />
    </label>
    <label className="wide">Verified college
      <select name="collegeId" required value={college?.id ?? ""} onChange={e => setSelected(e.target.value)}>
        <option value="">{lookup.isPending ? "Loading colleges…" : options.length ? "Choose college" : "No matches"}</option>
        {options.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
      </select>
    </label>
    {lookup.isError && <div role="alert">Unable to load colleges. <button type="button" onClick={() => lookup.refetch()}>Retry</button></div>}
    {academic && <label>Department
      <select key={college?.id ?? "none"} name="departmentId" disabled={!college?.departments.length}
        defaultValue={college?.id === initial ? department ?? "" : ""}>
        <option value="">No department selected</option>
        {college?.departments.map(d => <option key={d.id} value={d.id}>{d.name}</option>)}
      </select>
    </label>}
  </>;
}

export function Status({ value }: { value: string }) {
  return <span className="profile-status" data-status={value}>{value.toLowerCase()}</span>;
}
