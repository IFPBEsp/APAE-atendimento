import React from "react";
import { render, screen, fireEvent } from "@testing-library/react";
import "@testing-library/jest-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import AtendimentoCard from "../components/atendimentoCard";

const mockSearchParams = new URLSearchParams();

jest.mock("next/navigation", () => ({
  useParams: () => ({
    id: "a4000000-0000-4000-8000-000000000001",
  }),
  useSearchParams: () => mockSearchParams,
}));

function renderizarCard(pacienteNome?: string) {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: {
        retry: false,
      },
    },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <AtendimentoCard
        id="a9000000-0000-4000-8000-000000000001"
        data="10/05/2026"
        hora="09:00"
        numeracao="1"
        status={false}
        relatorio={[{ titulo: "Condicao antiga", descricao: "Condicao antiga" }]}
        atendimentos={[]}
        pacienteNome={pacienteNome}
      />
    </QueryClientProvider>,
  );
}

describe("AtendimentoCard - edição", () => {
  it("deve mostrar o nome do paciente no formulário de edição", () => {
    renderizarCard("Paciente Ficticio Um");

    fireEvent.click(screen.getAllByTitle("Editar atendimento")[0]);

    const campoNome = screen.getByTitle("Nome do paciente") as HTMLInputElement;
    expect(campoNome.value).toBe("Paciente Ficticio Um");
    expect(
      screen.queryByDisplayValue("Nome não informado"),
    ).not.toBeInTheDocument();
  });

  it("deve abrir a edição com a condição preenchida e o botão Salvar alterações", () => {
    renderizarCard("Paciente Ficticio Um");

    fireEvent.click(screen.getAllByTitle("Editar atendimento")[0]);

    expect(screen.getByPlaceholderText("campo vazio")).toHaveValue(
      "Condicao antiga",
    );
    expect(
      screen.getByRole("button", { name: /Salvar alterações/i }),
    ).toBeInTheDocument();
  });
});