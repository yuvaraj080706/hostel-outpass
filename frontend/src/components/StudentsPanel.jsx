import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import api, { errorMessage } from '../api.js';
import AuthImage from './AuthImage.jsx';

/** Student list with blacklist controls. Admins can also upload photos. */
export default function StudentsPanel({ canUploadPhoto = false }) {
  const queryClient = useQueryClient();

  const { data: students = [], isLoading } = useQuery({
    queryKey: ['students'],
    queryFn: async () => (await api.get('/students')).data,
  });

  const refresh = () => queryClient.invalidateQueries({ queryKey: ['students'] });

  const blacklist = useMutation({
    mutationFn: ({ userId, blacklisted, reason }) =>
      api.put(`/students/${userId}/blacklist`, { blacklisted, reason }),
    onSuccess: refresh,
  });

  const upload = useMutation({
    mutationFn: ({ userId, file }) => {
      const body = new FormData();
      body.append('file', file);
      return api.post(`/students/${userId}/photo`, body);
    },
    onSuccess: refresh,
  });

  const addToBlacklist = (s) => {
    const reason = window.prompt(`Why is ${s.name} being blacklisted?`);
    if (reason && reason.trim()) blacklist.mutate({ userId: s.userId, blacklisted: true, reason });
  };

  return (
    <section>
      {blacklist.isError && <p className="error" role="alert">{errorMessage(blacklist.error)}</p>}
      {upload.isError && <p className="error" role="alert">{errorMessage(upload.error)}</p>}
      {isLoading && <p className="muted">Loading...</p>}
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>Photo</th><th>Student</th><th>Register number</th><th>Room</th><th>Standing</th><th>Actions</th></tr>
          </thead>
          <tbody>
            {students.map((s) => (
              <tr key={s.userId}>
                <td><AuthImage fileId={s.photoFileId} name={s.name} className="photo-sm" /></td>
                <td>{s.name}</td>
                <td>{s.registerNumber}</td>
                <td>{s.hostel}, {s.room}</td>
                <td>
                  {s.blacklisted
                    ? <span className="badge tone-red" title={s.blacklistReason}>Blacklisted</span>
                    : <span className="badge tone-green">In good standing</span>}
                  {s.blacklisted && <div className="hint">{s.blacklistReason}</div>}
                </td>
                <td className="row-actions">
                  {s.blacklisted ? (
                    <button type="button" className="btn btn-quiet" onClick={() => blacklist.mutate({ userId: s.userId, blacklisted: false })}>
                      Remove from blacklist
                    </button>
                  ) : (
                    <button type="button" className="btn btn-quiet" onClick={() => addToBlacklist(s)}>Blacklist</button>
                  )}
                  {canUploadPhoto && (
                    <label className="btn btn-quiet file-btn">
                      Upload photo
                      <input
                        type="file"
                        accept="image/jpeg,image/png"
                        onChange={(e) => {
                          const file = e.target.files[0];
                          if (file) upload.mutate({ userId: s.userId, file });
                          e.target.value = '';
                        }}
                      />
                    </label>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
