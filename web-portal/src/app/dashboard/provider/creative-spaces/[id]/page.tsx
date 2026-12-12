"use client";

import { useEffect, useMemo, useState, type FormEvent } from "react";
import Link from "next/link";
import Image from "next/image";
import { useParams } from "next/navigation";

import ProtectedRoute from "@/components/auth/ProtectedRoute";
import DashboardLayout from "@/components/layout/DashboardLayout";

import { creativeSpaceService } from "@/services/creative-space.service";
import type {
  CreativeSpace,
  CreativeSpaceFormData,
  CreativeSpaceType,
} from "@/types/creative-space";

const inputClass =
  "w-full rounded-xl border border-[#E9DED2] px-3 py-2 text-sm outline-none transition focus:border-[#FF5A00] focus:ring-2 focus:ring-[#FFE1CC] disabled:cursor-not-allowed disabled:bg-[#F8F1E7]";

const labelClass = "mb-1.5 block text-sm font-medium text-[#49382D]";

function parseList(value: string): string[] {
  return [...new Set(
    value
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean),
  )];
}

function isValidImageUrl(imageUrl: string): boolean {
  try {
    const url = new URL(imageUrl);

    return (
      (url.protocol === "http:" || url.protocol === "https:") &&
      Boolean(url.hostname)
    );
  } catch {
    return false;
  }
}

function toFormData(space: CreativeSpace): CreativeSpaceFormData {
  return {
    name: space.name ?? "",
    spaceType: space.spaceType,
    description: space.description ?? "",
    address: space.address ?? "",
    dimensions: space.dimensions ?? "",
    capacity: space.capacity,
    artisticStyle: space.artisticStyle ?? "",
    lighting: space.lighting ?? "",
    ventilation: space.ventilation ?? "",
    acoustics: space.acoustics ?? "",
    amenities: space.amenities ?? [],
    operatingHours: space.operatingHours ?? {},
    policies: space.policies ?? "",
    hourlyPrice: space.hourlyPrice,
    images: space.images ?? [],
  };
}
function validateForm(
  form: CreativeSpaceFormData,
  imageUrls: string[],
  operatingHoursText: string,
): string | null {
  const name = form.name.trim();
  const description = (form.description ?? "").trim();
  const dimensions = form.dimensions.trim();
  const address = form.address.trim();
  const capacity = Number(form.capacity);
  const hourlyPrice = Number(form.hourlyPrice);

  if (name.length < 3 || name.length > 150) {
    return "Tên Creative Space phải có từ 3 đến 150 ký tự.";
  }

  if (description.length < 10 || description.length > 2000) {
    return "Mô tả phải có từ 10 đến 2000 ký tự.";
  }

  if (!dimensions || dimensions.length > 100) {
    return "Kích thước không được để trống và tối đa 100 ký tự.";
  }

  if (!address || address.length > 500) {
    return "Địa chỉ không được để trống và tối đa 500 ký tự.";
  }

  if (!Number.isInteger(capacity) || capacity < 1) {
    return "Sức chứa phải là số nguyên lớn hơn 0.";
  }

  if (!Number.isFinite(hourlyPrice) || hourlyPrice <= 0) {
    return "Giá thuê phải là số lớn hơn 0.";
  }

  if ((form.artisticStyle ?? "").length > 150) {
    return "Phong cách nghệ thuật tối đa 150 ký tự.";
  }

  if (
    (form.lighting ?? "").length > 500 ||
    (form.ventilation ?? "").length > 500
  ) {
    return "Thông tin ánh sáng và thông gió tối đa 500 ký tự.";
  }

  if ((form.acoustics ?? "").length > 500) {
    return "Thông tin âm học tối đa 500 ký tự.";
  }

  if (operatingHoursText.length > 100) {
    return "Gi\u1EDD ho\u1EA1t \u0111\u1ED9ng t\u1ED1i \u0111a 100 k\u00FD t\u1EF1.";
  }

  if ((form.policies ?? "").length > 2000) {
    return "Quy định sử dụng tối đa 2000 ký tự.";
  }

  if (parseList((form.amenities ?? []).join(", ")).join(", ").length > 1000) {
    return "Danh sách tiện ích tối đa 1000 ký tự.";
  }

  if (imageUrls.some((url) => !isValidImageUrl(url))) {
    return "Có URL hình ảnh không hợp lệ. Chỉ chấp nhận URL http:// hoặc https://.";
  }

  if (imageUrls.join(", ").length > 3000) {
    return "Danh sách URL hình ảnh tối đa 3000 ký tự.";
  }

  return null;
}
function PreviewImage({ imageUrl }: { imageUrl: string }) {
  const [imageError, setImageError] = useState(false);

  return (
    <div className="relative aspect-video overflow-hidden rounded-xl bg-[#F8F1E7]">
      {!imageError ? (
        <Image
          src={imageUrl}
          alt="Ảnh Creative Space"
          fill
          unoptimized
          sizes="(max-width: 640px) 100vw, 33vw"
          className="object-cover"
          onError={() => setImageError(true)}
        />
      ) : (
        <div className="flex h-full flex-col items-center justify-center gap-2 text-[#A39487]">
          <span className="text-3xl" aria-hidden="true">
            📷
          </span>
          <span className="text-xs">Không thể tải hình ảnh</span>
        </div>
      )}
    </div>
  );
}

function formatDate(value: string): string {
  const date = new Date(value);

  return Number.isNaN(date.getTime())
    ? "Chưa xác định"
    : date.toLocaleString("vi-VN");
}

function CreativeSpaceDetailContent() {
  const params = useParams<{ id: string }>();
  const id = params.id;

  const [space, setSpace] = useState<CreativeSpace | null>(null);
  const [form, setForm] = useState<CreativeSpaceFormData | null>(null);

  const [operatingHoursText, setOperatingHoursText] = useState("");
  const [amenitiesText, setAmenitiesText] = useState("");
  const [imagesText, setImagesText] = useState("");

  const [loading, setLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const imageUrls = useMemo(
    () => parseList(imagesText),
    [imagesText],
  );

  const invalidImageUrls = useMemo(
    () => imageUrls.filter((url) => !isValidImageUrl(url)),
    [imageUrls],
  );

  const validImageUrls = useMemo(
    () => imageUrls.filter(isValidImageUrl),
    [imageUrls],
  );

  // Tải lại thông tin khi ID thay đổi.
  useEffect(() => {
    let cancelled = false;

    const fetchSpace = async () => {
      setLoading(true);
      setError("");
      setSuccess("");
      setSpace(null);
      setForm(null);

      try {
        const data = await creativeSpaceService.getById(id);

        if (cancelled) return;

        if (!data) {
          setError("Không tìm thấy Creative Space này.");
          return;
        }

        setSpace(data);
        setForm(toFormData(data));

        setOperatingHoursText(String(data.operatingHours?.description ?? ""));
        setAmenitiesText((data.amenities ?? []).join(", "));
        setImagesText((data.images ?? []).join(", "));
      } catch {
        if (!cancelled) {
          setError("Không thể tải thông tin Creative Space.");
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    void fetchSpace();

    return () => {
      cancelled = true;
    };
  }, [id]);

  // Cập nhật một trường trong form.
  const updateField = <K extends keyof CreativeSpaceFormData>(
    field: K,
    value: CreativeSpaceFormData[K],
  ) => {
    setForm((previous) =>
      previous
        ? {
            ...previous,
            [field]: value,
          }
        : previous,
    );

    setError("");
    setSuccess("");
  };

  // Cập nhật các trường dạng danh sách.
  const updateListField = (
    field: "amenities" | "images",
    value: string,
  ) => {
    if (field === "amenities") {
      setAmenitiesText(value);
    } else {
      setImagesText(value);
    }

    updateField(field, parseList(value));
  };
  // Lưu thay đổi Creative Space.
  const handleSave = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (!space || !form || space.status === "INACTIVE") return;
    if (isSaving) return;

    const validationError = validateForm(form, imageUrls, operatingHoursText.trim());

    if (validationError) {
      setError(validationError);
      setSuccess("");
      return;
    }

    setIsSaving(true);
    setError("");
    setSuccess("");

    const hoursDescription = operatingHoursText.trim();

    const submission: CreativeSpaceFormData = {
      ...form,
      name: form.name.trim(),
      description: (form.description ?? "").trim(),
      dimensions: form.dimensions.trim(),
      address: form.address.trim(),
      capacity: Number(form.capacity),
      hourlyPrice: Number(form.hourlyPrice),
      artisticStyle: (form.artisticStyle ?? "").trim(),
      lighting: (form.lighting ?? "").trim(),
      ventilation: (form.ventilation ?? "").trim(),
      acoustics: (form.acoustics ?? "").trim(),
      operatingHours: hoursDescription
        ? { description: hoursDescription }
        : {},
      policies: (form.policies ?? "").trim(),
      amenities: parseList(amenitiesText),
      images: validImageUrls,
    };
    try {
      const updated = await creativeSpaceService.update(id, submission);

      setSpace(updated);
      setForm(toFormData(updated));

      setOperatingHoursText(String(updated.operatingHours?.description ?? ""));
      setAmenitiesText((updated.amenities ?? []).join(", "));
      setImagesText((updated.images ?? []).join(", "));

      setSuccess("Cập nhật Creative Space thành công!");
    } catch {
      setError("Không thể cập nhật Creative Space. Vui lòng thử lại.");
    } finally {
      setIsSaving(false);
    }
  };
  // Trạng thái đang tải.
  if (loading) {
    return (
      <DashboardLayout title="Chi tiết Creative Space">
        <div className="flex min-h-[300px] items-center justify-center">
          <div className="text-center">
            <div className="mx-auto h-8 w-8 animate-spin rounded-full border-4 border-[#E9DED2] border-t-[#FF5A00]" />
            <p className="mt-4 text-sm text-[#806F62]">
              Đang tải thông tin Creative Space...
            </p>
          </div>
        </div>
      </DashboardLayout>
    );
  }

  // Không tìm thấy Creative Space.
  if (!space || !form) {
    return (
      <DashboardLayout title="Chi tiết Creative Space">
        <div className="mx-auto max-w-3xl rounded-xl border border-[#E9DED2] bg-white p-8 text-center shadow-sm">
          <h1 className="text-xl font-semibold text-[#49382D]">
            Không tìm thấy Creative Space
          </h1>

          <p className="mt-2 text-sm text-[#806F62]">
            {error || "Creative Space không tồn tại hoặc không thể truy cập."}
          </p>

          <Link
            href="/dashboard/provider/creative-spaces"
            className="mt-6 inline-block rounded-xl bg-[#FF5A00] px-5 py-2.5 text-sm font-medium text-white hover:bg-[#E94F00]"
          >
            Quay lại danh sách
          </Link>
        </div>
      </DashboardLayout>
    );
  }

  const isInactive = space.status === "INACTIVE";
  const isBusy = isSaving;

  return (
    <DashboardLayout title="Chi tiết Creative Space">
      <div className="mx-auto max-w-5xl space-y-6">
        {/* Tiêu đề */}
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <Link
              href="/dashboard/provider/creative-spaces"
              className="text-sm text-[#FF5A00] hover:underline"
            >
              ← Quay lại danh sách
            </Link>

            <h1 className="mt-3 text-2xl font-bold text-[#49382D]">
              Chi tiết Creative Space
            </h1>

            <p className="mt-1 text-sm text-[#806F62]">
              Xem và quản lý thông tin không gian của bạn.
            </p>
          </div>

          <span
            className={`w-fit rounded-full px-3 py-1 text-sm font-medium ${
              space.availabilityStatus === "AVAILABLE"
                ? "bg-green-100 text-green-700"
                : space.availabilityStatus === "MAINTENANCE"
                  ? "bg-amber-100 text-amber-700"
                  : space.availabilityStatus === "UNAVAILABLE"
                    ? "bg-[#F8F1E7] text-[#806F62]"
                    : "bg-gray-100 text-gray-700"
            }`}
          >
            {space.availabilityStatus === "AVAILABLE" ? "Có sẵn" : space.availabilityStatus === "MAINTENANCE" ? "Đang bảo trì" : space.availabilityStatus === "UNAVAILABLE" ? "Không khả dụng" : "Chưa xác định"}
          </span>
        </div>

        {/* Thông báo */}
        {error && (
          <div
            role="alert"
            className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
          >
            {error}
          </div>
        )}

        {success && (
          <div
            role="status"
            className="rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700"
          >
            {success}
          </div>
        )}

        {isInactive && (
          <div className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
            Creative Space này đã ngừng hoạt động. Bạn chỉ có thể xem thông
            tin, không thể chỉnh sửa hoặc ngừng hoạt động thêm lần nữa.
          </div>
        )}

        <form
          onSubmit={handleSave}
          className="space-y-6 rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm sm:p-7"
        >
          <fieldset disabled={isInactive || isBusy} className="space-y-6">
            {/* Thông tin cơ bản */}
            <section className="space-y-4">
              <h2 className="border-b border-[#E9DED2] pb-2 text-lg font-semibold text-[#49382D]">
                Thông tin cơ bản
              </h2>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="name" className={labelClass}>
                    Tên Creative Space *
                  </label>
                  <input
                    id="name"
                    className={inputClass}
                    value={form.name}
                    onChange={(event) =>
                      updateField("name", event.target.value)
                    }
                    minLength={3}
                    maxLength={150}
                    required
                  />
                </div>

                <div>
                  <label htmlFor="spaceType" className={labelClass}>
                    Loại không gian *
                  </label>
                  <select
                    id="spaceType"
                    className={inputClass}
                    value={form.spaceType}
                    onChange={(event) =>
                      updateField(
                        "spaceType",
                        event.target.value as CreativeSpaceType,
                      )
                    }
                  >
                    <option value="DARKROOM">Darkroom</option>
                    <option value="STUDIO">Studio</option>
                  </select>
                </div>

                <div className="sm:col-span-2">
                  <label htmlFor="description" className={labelClass}>
                    Mô tả *
                  </label>
                  <textarea
                    id="description"
                    className={inputClass}
                    rows={4}
                    value={form.description ?? ""}
                    onChange={(event) =>
                      updateField("description", event.target.value)
                    }
                    minLength={10}
                    maxLength={2000}
                    required
                  />
                </div>

                <div>
                  <label htmlFor="dimensions" className={labelClass}>
                    Kích thước *
                  </label>
                  <input
                    id="dimensions"
                    className={inputClass}
                    value={form.dimensions}
                    onChange={(event) =>
                      updateField("dimensions", event.target.value)
                    }
                    maxLength={100}
                    placeholder="Ví dụ: 50m²"
                    required
                  />
                </div>

                <div>
                  <label htmlFor="capacity" className={labelClass}>
                    Sức chứa (người) *
                  </label>
                  <input
                    id="capacity"
                    type="number"
                    min={1}
                    step={1}
                    className={inputClass}
                    value={form.capacity}
                    onChange={(event) =>
                      updateField("capacity", Number(event.target.value))
                    }
                    required
                  />
                </div>

                <div className="sm:col-span-2">
                  <label htmlFor="address" className={labelClass}>
                    Địa chỉ *
                  </label>
                  <input
                    id="address"
                    className={inputClass}
                    value={form.address}
                    onChange={(event) =>
                      updateField("address", event.target.value)
                    }
                    maxLength={500}
                    required
                  />
                </div>
              </div>
            </section>

            {/* Đặc điểm không gian */}
            <section className="space-y-4">
              <h2 className="border-b border-[#E9DED2] pb-2 text-lg font-semibold text-[#49382D]">
                Đặc điểm không gian
              </h2>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="artisticStyle" className={labelClass}>
                    Phong cách nghệ thuật
                  </label>
                  <input
                    id="artisticStyle"
                    className={inputClass}
                    value={form.artisticStyle ?? ""}
                    onChange={(event) =>
                      updateField("artisticStyle", event.target.value)
                    }
                    maxLength={150}
                  />
                </div>

                <div>
                  <label htmlFor="lighting" className={labelClass}>
                    Hệ thống ánh sáng
                  </label>
                  <input
                    id="lighting"
                    className={inputClass}
                    value={form.lighting ?? ""}
                    onChange={(event) =>
                      updateField("lighting", event.target.value)
                    }
                    maxLength={500}
                  />
                </div>

                <div>
                  <label htmlFor="ventilation" className={labelClass}>
                    Hệ thống thông gió
                  </label>
                  <input
                    id="ventilation"
                    className={inputClass}
                    value={form.ventilation ?? ""}
                    onChange={(event) =>
                      updateField("ventilation", event.target.value)
                    }
                    maxLength={500}
                  />
                </div>

                <div>
                  <label htmlFor="acoustics" className={labelClass}>
                    Hệ thống âm học
                  </label>
                  <input
                    id="acoustics"
                    className={inputClass}
                    value={form.acoustics ?? ""}
                    onChange={(event) =>
                      updateField("acoustics", event.target.value)
                    }
                    maxLength={500}
                  />
                </div><div>
                  <label htmlFor="amenities" className={labelClass}>
                    Tiện ích
                  </label>
                  <textarea
                    id="amenities"
                    className={inputClass}
                    rows={3}
                    value={amenitiesText}
                    onChange={(event) =>
                      updateListField("amenities", event.target.value)
                    }
                    maxLength={1000}
                    placeholder="Phân cách bằng dấu phẩy"
                  />
                </div>
              </div>
            </section>

            {/* Giá thuê và quy định */}
            <section className="space-y-4">
              <h2 className="border-b border-[#E9DED2] pb-2 text-lg font-semibold text-[#49382D]">
                Giá thuê và quy định
              </h2>

              <div className="grid gap-4 sm:grid-cols-2">
                                <div>
                  <label htmlFor="hourlyPrice" className={labelClass}>
                    Giá thuê (VND / giờ) *
                  </label>
                  <input
                    id="hourlyPrice"
                    type="number"
                    min={1}
                    step="any"
                    className={inputClass}
                    value={form.hourlyPrice || ""}
                    onChange={(event) =>
                      updateField("hourlyPrice", Number(event.target.value))
                    }
                    required
                  />
                </div>
                <div>
                  <label htmlFor="operatingHours" className={labelClass}>
                    Giờ hoạt động
                  </label>
                  <input
                    id="operatingHours"
                    className={inputClass}
                    value={operatingHoursText}
                    onChange={(event) =>
                      setOperatingHoursText(event.target.value)
                    }
                    maxLength={100}
                    placeholder="Ví dụ: 08:00 - 22:00"
                  />
                </div>
<div className="sm:col-span-2">
                  <label htmlFor="policies" className={labelClass}>
                    Chính sách sử dụng
                  </label>
                  <textarea
                    id="policies"
                    className={inputClass}
                    rows={4}
                    value={form.policies ?? ""}
                    onChange={(event) =>
                      updateField("policies", event.target.value)
                    }
                    maxLength={2000}
                  />
                </div>
              </div>
            </section>

            {/* Hình ảnh */}
            <section className="space-y-4">
              <h2 className="border-b border-[#E9DED2] pb-2 text-lg font-semibold text-[#49382D]">
                Hình ảnh Creative Space
              </h2>

              <div>
                <label htmlFor="images" className={labelClass}>
                  Danh sách URL hình ảnh
                </label>
                <textarea
                  id="images"
                  className={inputClass}
                  rows={3}
                  value={imagesText}
                  onChange={(event) =>
                    updateListField("images", event.target.value)
                  }
                  maxLength={3000}
                  placeholder="Nhập các URL, phân cách bằng dấu phẩy"
                />

                <p className="mt-2 text-xs text-[#806F62]">
                  Chỉ chấp nhận URL bắt đầu bằng http:// hoặc https://.
                  Hiện tại chưa hỗ trợ tải ảnh trực tiếp từ máy tính.
                </p>
              </div>

              {invalidImageUrls.length > 0 && (
                <div
                  role="alert"
                  className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700"
                >
                  <p className="font-medium">
                    Có {invalidImageUrls.length} URL không hợp lệ:
                  </p>
                  <ul className="mt-2 list-inside list-disc break-all">
                    {invalidImageUrls.map((url, index) => (
                      <li key={`${url}-${index}`}>{url}</li>
                    ))}
                  </ul>
                </div>
              )}

              {validImageUrls.length > 0 && (
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-semibold text-[#49382D]">
                      Xem trước hình ảnh
                    </h3>
                    <span className="text-xs text-[#806F62]">
                      {validImageUrls.length} ảnh hợp lệ
                    </span>
                  </div>

                  <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                    {validImageUrls.map((url, index) => (
                      <div key={`${url}-${index}`} className="space-y-2">
                        <PreviewImage imageUrl={url} />
                        <p className="truncate text-xs text-[#806F62]">
                          Hình ảnh {index + 1}: {url}
                        </p>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </section>
          </fieldset>

          {/* Nút thao tác */}
          <div className="flex flex-col gap-3 border-t border-[#E9DED2] pt-5 sm:flex-row sm:justify-between">
            <button
              type="button"
              disabled={true}
              className="rounded-xl border border-red-300 px-5 py-2.5 text-sm font-medium text-red-600 transition hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-50"
            >
              Chưa hỗ trợ ngừng hoạt động
            </button>

            <div className="flex flex-col gap-3 sm:flex-row">
              <Link
                href="/dashboard/provider/creative-spaces"
                className="rounded-xl border border-[#E9DED2] px-5 py-2.5 text-center text-sm font-medium text-[#49382D] hover:bg-[#FFF9F2]"
              >
                Quay lại
              </Link>

              <button
                type="submit"
                disabled={isInactive || isBusy || invalidImageUrls.length > 0}
                className="rounded-xl bg-[#FF5A00] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#E94F00] disabled:cursor-not-allowed disabled:opacity-50"
              >
                {isSaving ? "Đang lưu..." : "Lưu thay đổi"}
              </button>
            </div>
          </div>
        </form>

        <div className="text-xs text-[#A39487]">
          Ngày tạo: {formatDate(space.createdAt)}
          {" · "}
          Cập nhật lần cuối: {formatDate(space.updatedAt)}
        </div>
      </div>
    </DashboardLayout>
  );
}

export default function ProviderCreativeSpaceDetailPage() {
  return (
    <ProtectedRoute allowedRoles={["SERVICE_PROVIDER"]}>
      <CreativeSpaceDetailContent />
    </ProtectedRoute>
  );
}
