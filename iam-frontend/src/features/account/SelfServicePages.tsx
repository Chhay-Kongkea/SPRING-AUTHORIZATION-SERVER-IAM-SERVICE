import { useState } from "react";
import { useForm } from "react-hook-form";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { format } from "date-fns";
import { toast } from "sonner";
import { iamApi } from "../../api";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader } from "../../components/ui/card";
import { Input } from "../../components/ui/input";
import { Label } from "../../components/ui/label";
import { Alert, AlertDescription } from "../../components/ui/alert";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from "../../components/ui/alert-dialog";

type ProfileForm = {
  givenName: string;
  familyName: string;
  phoneNumber: string;
  pictureUrl: string;
  locale: "en" | "km";
};

export function ProfilePage() {
  const queryClient = useQueryClient();

  const profile = useQuery({
    queryKey: ["me"],
    queryFn: iamApi.me,
  });

  const form = useForm<ProfileForm>({
    values: {
      givenName: profile.data?.name.split(" ")[0] ?? "",
      familyName: profile.data?.name.split(" ").slice(1).join(" ") ?? "",
      phoneNumber: profile.data?.phoneNumber ?? "",
      pictureUrl: profile.data?.pictureUrl ?? "",
      locale: profile.data?.locale === "km" ? "km" : "en",
    },
  });

  const update = useMutation({
    mutationFn: iamApi.updateMe,
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["me"] });
      toast.success("Profile updated");
    },
  });

  if (profile.isLoading) {
    return <div className="card">Loading profile…</div>;
  }

  if (profile.isError) {
    return (
        <Alert variant="destructive">
          <AlertDescription>
            Unable to load your profile.
          </AlertDescription>
        </Alert>
    );
  }

  return (
      <Card>
        <CardHeader>
          <h1 className="text-2xl font-bold">Profile</h1>
          <p className="muted">
            Manage your personal account information.
          </p>
        </CardHeader>

        <CardContent>
          <div className="mb-6 flex items-center gap-4">
            <div className="grid h-16 w-16 place-items-center overflow-hidden rounded-full bg-violet-100 text-xl font-bold text-violet-700">
              {profile.data?.pictureUrl ? (
                  <img
                      className="h-full w-full object-cover"
                      src={profile.data.pictureUrl}
                      alt="Profile"
                  />
              ) : (
                  profile.data?.name.slice(0, 1).toUpperCase()
              )}
            </div>

            <div>
              <p className="font-semibold">{profile.data?.username}</p>
              <p className="muted">{profile.data?.email}</p>
            </div>
          </div>

          <form
              className="grid gap-4 md:grid-cols-2"
              onSubmit={form.handleSubmit((values) => update.mutate(values))}
          >
            <div>
              <Label htmlFor="givenName">Given name</Label>
              <Input
                  id="givenName"
                  {...form.register("givenName", { required: true })}
              />
            </div>

            <div>
              <Label htmlFor="familyName">Family name</Label>
              <Input
                  id="familyName"
                  {...form.register("familyName", { required: true })}
              />
            </div>

            <div>
              <Label htmlFor="phoneNumber">Phone number</Label>
              <Input
                  id="phoneNumber"
                  placeholder="+855..."
                  {...form.register("phoneNumber")}
              />
            </div>

            <div>
              <Label htmlFor="pictureUrl">Profile picture URL</Label>
              <Input
                  id="pictureUrl"
                  {...form.register("pictureUrl")}
              />
            </div>

            <div>
              <Label htmlFor="locale">Language</Label>
              <select
                  id="locale"
                  className="input"
                  {...form.register("locale")}
              >
                <option value="en">English</option>
                <option value="km">Khmer</option>
              </select>
            </div>

            <div className="flex items-end gap-2">
              <Button type="submit" disabled={update.isPending}>
                {update.isPending ? "Saving…" : "Save changes"}
              </Button>

              <Button
                  type="button"
                  variant="outline"
                  onClick={() => form.reset()}
              >
                Cancel
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
  );
}

export function AccountActivityPage() {
  const [eventType, setEventType] = useState("");

  const activity = useQuery({
    queryKey: ["account-activity", eventType],
    queryFn: () =>
        iamApi.activity({
          limit: 50,
          eventType: eventType || undefined,
        }),
  });

  return (
      <Card>
        <CardHeader>
          <div className="row">
            <div>
              <h1 className="text-2xl font-bold">Account activity</h1>
              <p className="muted">
                Security-related changes on your account.
              </p>
            </div>

            <select
                className="input max-w-xs"
                value={eventType}
                onChange={(event) => setEventType(event.target.value)}
            >
              <option value="">All events</option>
              <option value="PROFILE_UPDATED">Profile updates</option>
              <option value="PASSWORD_CHANGED">Password changes</option>
              <option value="DEACTIVATION_REQUESTED">
                Deactivation requests
              </option>
            </select>
          </div>
        </CardHeader>

        <CardContent>
          {activity.isLoading && <p>Loading activity…</p>}

          {activity.isError && (
              <Alert variant="destructive">
                <AlertDescription>
                  Unable to load account activity.
                </AlertDescription>
              </Alert>
          )}

          {!activity.isLoading && !activity.data?.length && (
              <p className="muted">No account activity found.</p>
          )}

          <div className="table-wrap">
            <table>
              <thead>
              <tr>
                <th>Event</th>
                <th>Description</th>
                <th>Time</th>
              </tr>
              </thead>

              <tbody>
              {activity.data?.map((item) => (
                  <tr key={item.id}>
                    <td>{item.eventType}</td>
                    <td>{item.description}</td>
                    <td>{format(new Date(item.occurredAt), "PPpp")}</td>
                  </tr>
              ))}
              </tbody>
            </table>
          </div>
        </CardContent>
      </Card>
  );
}

export function DeactivationPage() {
  const queryClient = useQueryClient();
  const [reason, setReason] = useState("");

  const status = useQuery({
    queryKey: ["deactivation-status"],
    queryFn: iamApi.deactivationStatus,
  });

  const request = useMutation({
    mutationFn: () => iamApi.requestDeactivation(reason),
    onSuccess: async () => {
      await queryClient.invalidateQueries({
        queryKey: ["deactivation-status"],
      });
      toast.success("Deactivation request submitted");
    },
  });

  const pending = status.data?.status === "REQUESTED";

  return (
      <Card>
        <CardHeader>
          <h1 className="text-2xl font-bold">Deactivate account</h1>
          <p className="muted">
            Request account deactivation. Your account will not be permanently deleted.
          </p>
        </CardHeader>

        <CardContent>
          <Alert className="mb-5 border-amber-200 bg-amber-50 text-amber-900">
            <AlertDescription>
              After submitting, you may lose access to applications and account
              data according to the IAM account lifecycle policy.
            </AlertDescription>
          </Alert>

          {status.data && (
              <p className="mb-4">
                Current request status: <strong>{status.data.status}</strong> ·{" "}
                {format(new Date(status.data.requestedAt), "PPpp")}
              </p>
          )}

          <div className="space-y-2">
            <Label htmlFor="deactivation-reason">
              Reason (optional)
            </Label>

            <textarea
                id="deactivation-reason"
                className="input min-h-28 py-3"
                maxLength={500}
                value={reason}
                onChange={(event) => setReason(event.target.value)}
            />
          </div>

          <AlertDialog>
            <AlertDialogTrigger asChild>
              <Button
                  className="mt-5"
                  variant="default"
                  disabled={pending || status.isLoading}
              >
                {pending ? "Request pending" : "Request deactivation"}
              </Button>
            </AlertDialogTrigger>

            <AlertDialogContent>
              <AlertDialogHeader>
                <AlertDialogTitle>
                  Submit deactivation request?
                </AlertDialogTitle>

                <AlertDialogDescription>
                  This creates a deactivation request for your own account.
                  Continue only if you understand the consequences.
                </AlertDialogDescription>
              </AlertDialogHeader>

              <AlertDialogFooter>
                <AlertDialogCancel>Cancel</AlertDialogCancel>

                <AlertDialogAction onClick={() => request.mutate()}>
                  Confirm request
                </AlertDialogAction>
              </AlertDialogFooter>
            </AlertDialogContent>
          </AlertDialog>
        </CardContent>
      </Card>
  );
}