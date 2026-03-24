import { useEffect, useState } from "react";
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';

export interface ReviewDisplayDto {
  id: number;
  userName: string;
  anonymous: boolean;
  rating: number;
  comment: string;
  createdAt: string;
  helpfulVotes: number;
  unhelpfulVotes: number;
}

interface ProductReviewsProps {
  productId: number;
}

export default function ProductReviews({ productId }: ProductReviewsProps) {
  const [reviews, setReviews] = useState<ReviewDisplayDto[]>([]);
  const [sort, setSort] = useState<"helpful" | "unhelpful" | "date">("helpful");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    async function fetchReviews() {
      setLoading(true);
      setError("");
      try {
        const res = await fetchWithRefresh(`/api/products/${productId}/reviews?type=written&sort=${sort}`);
        if (!res.ok) throw new Error("Failed to fetch reviews");
        const data = await res.json();
        setReviews(data.content || []);
      } catch (err: any) {
        setError(err.message || "Unknown error");
      } finally {
        setLoading(false);
      }
    }
    fetchReviews();
  }, [productId, sort]);

  return (
    <div style={{ marginTop: "2rem" }}>
      <h2>Customer Reviews</h2>
      <div style={{ marginBottom: "1rem" }}>
        <label htmlFor="review-sort">Sort by: </label>
        <select id="review-sort" value={sort} onChange={e => setSort(e.target.value as any)}>
          <option value="helpful">Most Helpful</option>
          <option value="unhelpful">Most Unhelpful</option>
          <option value="date">Newest</option>
        </select>
      </div>
      {loading && <div>Loading reviews...</div>}
      {error && <div style={{ color: "red" }}>{error}</div>}
      {reviews.length === 0 && !loading && <div>No written reviews yet.</div>}
      <ul style={{ listStyle: "none", padding: 0 }}>
        {reviews.map(review => (
          <li key={review.id} style={{ borderBottom: "1px solid #eee", padding: "1rem 0" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "0.5rem" }}>
              <strong>{review.anonymous ? "Anonymous" : review.userName}</strong>
              <span style={{ color: "#f5a623" }}>{"★".repeat(Math.round(review.rating))}</span>
              <span style={{ color: "#888" }}>{new Date(review.createdAt).toLocaleDateString()}</span>
            </div>
            <div style={{ margin: "0.5rem 0" }}>{review.comment}</div>
            <div style={{ fontSize: "0.9rem", color: "#666" }}>
              Helpful: {review.helpfulVotes} | Unhelpful: {review.unhelpfulVotes}
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}
