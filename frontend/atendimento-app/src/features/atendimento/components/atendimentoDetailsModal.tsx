import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogTitle,
} from "@/components/ui/dialog";
import { Calendar, Clock, FileText, X } from "lucide-react";
import { Relatorio } from "../types";

interface AtendimentoDetailsModalProps {
  isOpen: boolean;
  onClose: () => void;
  data: string;
  hora?: string;
  numeracao?: string;
  relatorios?: Relatorio[];
  onEdit?: () => void;
}

export function AtendimentoDetailsModal({
  isOpen,
  onClose,
  data,
  hora,
  numeracao,
  relatorios,
  onEdit,
}: AtendimentoDetailsModalProps) {
  const listaRelatorios = relatorios ?? [];

  const handleEdit = () => {
    onClose();
    onEdit?.();
  };

  return (
    <Dialog open={isOpen} onOpenChange={onClose}>
      <DialogContent className="flex flex-col w-[95vw] max-w-2xl sm:max-w-2xl max-h-[85vh] p-0 gap-0 rounded-[30px] overflow-hidden bg-white border-t-[6px] border-t-[#165BAA] [&>button]:hidden">
        <div className="flex items-start justify-between px-5 pt-4 pb-3 shrink-0">
          <div className="space-y-2">
            <div className="flex items-center gap-3">
              {numeracao && (
                <span className="w-6 h-6 rounded-full bg-[#165BAA] text-white text-[11px] flex items-center justify-center font-semibold">
                  {String(numeracao).padStart(2, "0")}
                </span>
              )}
              <DialogTitle className="text-xl font-bold text-[#344054]">
                Detalhes do Atendimento
              </DialogTitle>
            </div>

            <div className="flex items-center gap-2">
              <span className="flex items-center gap-1.5 h-8 px-3 rounded-full border border-[#D0D5DD] bg-white text-[13px] font-medium text-[#344054]">
                <Calendar className="w-[14px] h-[14px] text-[#667085]" />
                {data}
              </span>
              {hora && (
                <span className="flex items-center gap-1.5 h-8 px-3 rounded-full border border-[#D0D5DD] bg-white text-[13px] font-medium text-[#344054]">
                  <Clock className="w-[14px] h-[14px] text-[#667085]" />
                  {hora}
                </span>
              )}
            </div>
          </div>

          <button
            onClick={onClose}
            className="text-[#344054] hover:cursor-pointer hover:bg-gray-100 p-1 rounded-full transition"
            title="Fechar"
          >
            <X size={24} />
          </button>
        </div>

        <div className="h-[2px] bg-[#E8EEF7] mx-5 shrink-0"></div>

        <div className="flex-1 overflow-y-auto custom-scrollbar px-5 py-4">
          {listaRelatorios.length === 0 ? (
            <div className="flex flex-col items-center justify-center gap-2 py-10 text-center">
              <FileText className="w-8 h-8 text-[#667085]" />
              <p className="text-sm font-semibold text-[#344054]">
                Nenhum relatório registrado
              </p>
              <p className="text-sm text-[#667085]">
                Este atendimento ainda não possui relatórios.
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {listaRelatorios.map((relatorio, index) => {
                const titulo = relatorio.titulo?.trim();
                const descricao = relatorio.descricao?.trim();
                const mostrarDescricao = !!descricao && descricao !== titulo;

                return (
                  <div
                    key={relatorio.id ?? index}
                    className="flex items-start gap-3 rounded-xl border border-[#E5E7EB] bg-[#F9FAFB] p-4"
                  >
                    <FileText className="w-4 h-4 mt-0.5 text-[#165BAA] shrink-0" />
                    <div className="space-y-1 min-w-0">
                      {titulo && (
                        <h3 className="text-base font-bold text-[#344054] break-words">
                          {titulo}
                        </h3>
                      )}
                      {mostrarDescricao && (
                        <p className="text-sm text-[#555555] leading-relaxed whitespace-pre-wrap break-words">
                          {descricao}
                        </p>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <DialogFooter className="px-5 py-4 border-t border-[#E8EEF7] shrink-0 flex-row justify-end gap-2">
          {onEdit && (
            <Button
              type="button"
              variant="outline"
              onClick={handleEdit}
              className="rounded-full border-2 border-[#165BAA] text-[#165BAA] hover:bg-blue-50 bg-white font-bold cursor-pointer"
            >
              Editar atendimento
            </Button>
          )}
          <Button
            type="button"
            onClick={onClose}
            className="rounded-full bg-[#165BAA] hover:bg-[#134e8f] text-white font-bold cursor-pointer"
          >
            Fechar
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
